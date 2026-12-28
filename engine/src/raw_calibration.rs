//! Experimental calibration math only. No default phone profiles, spectral matrices or lux ratios.
//! The Android RAW lab currently collects numeric observations; this module is not linked into its APK.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct SetupKey {
    pub device: String,
    pub camera: String,
    pub fixture: String,
    pub diffuser: String,
    pub iso: u32,
    pub exposure_ns: u64,
}
impl SetupKey {
    fn valid(&self) -> bool {
        [&self.device, &self.camera, &self.fixture, &self.diffuser]
            .iter().all(|s| !s.trim().is_empty()) && self.iso > 0 && self.exposure_ns > 0
    }
}

#[derive(Debug, Clone, Copy)]
pub struct RawSample {
    /// Actual CFA mapping must be verified: ordered R, G1, G2, B, not arbitrary Bayer parities.
    pub dn: [f64; 4],
    pub black_dn: [f64; 4],
    pub white_dn: f64,
}
pub fn raw_to_linear_rgb(raw: RawSample) -> Option<[f64; 3]> {
    if !raw.white_dn.is_finite() || raw.white_dn <= 0.0 { return None; }
    let mut v = [0.0; 4];
    for i in 0..4 {
        let (x, b) = (raw.dn[i], raw.black_dn[i]);
        if !x.is_finite() || !b.is_finite() || b < 0.0 || b >= raw.white_dn || x < b || x >= raw.white_dn {
            return None;
        }
        v[i] = (x-b)/(raw.white_dn-b);
    }
    Some([v[0], (v[1]+v[2])*0.5, v[3]])
}

#[derive(Debug, Clone)]
pub struct SpectralCorrection {
    /// Empirically validated, setup-specific coefficients only. No generic sRGB defaults.
    pub matrix: [[f64;3];3],
    pub signal_weights: [f64;3],
}
impl SpectralCorrection {
    /// Dimensionless calibration signal, not lux or photon flux.
    pub fn signal(&self, raw: RawSample) -> Option<f64> {
        let rgb=raw_to_linear_rgb(raw)?;
        if self.matrix.iter().flatten().chain(self.signal_weights.iter()).any(|x| !x.is_finite()) {
            return None;
        }
        let out=self.matrix.map(|row| row.iter().zip(rgb.iter()).map(|(a,b)| a*b).sum::<f64>());
        let signal=self.signal_weights.iter().zip(out.iter()).map(|(a,b)| a*b).sum::<f64>();
        (signal.is_finite() && signal>=0.0).then_some(signal)
    }
}

#[derive(Debug, Clone, Copy)]
pub struct ReferencePoint {
    pub signal:f64,
    /// Independent quantum-meter reading, not estimated by another phone.
    pub ppfd:f64,
}
impl ReferencePoint {
    fn valid(&self)->bool {
        self.signal.is_finite() && self.signal>=0.0 && self.ppfd.is_finite() && self.ppfd>=0.0 && self.ppfd<=100_000.0
    }
}
#[derive(Debug, Clone)]
pub struct CalibrationCurve { points: Vec<ReferencePoint> }
impl CalibrationCurve {
    /// Require a substantial monotonic dataset; this is a software guard, not an accreditation rule.
    pub fn new(points: Vec<ReferencePoint>) -> Option<Self> {
        if !(20..=100).contains(&points.len()) || points.iter().any(|p| !p.valid()) ||
           points.windows(2).any(|p| p[0].signal>=p[1].signal || p[0].ppfd>p[1].ppfd) { return None; }
        if points.last()?.ppfd <= points.first()?.ppfd { return None; }
        Some(Self{points})
    }
    /// Piecewise-linear empirical PPFD fit; no extrapolation. Already calibrated to PPFD, so
    /// DO NOT apply a second lux-to-PPFD conversion.
    pub fn interpolate(&self,signal:f64)->Option<f64> {
        if !signal.is_finite() || signal<self.points.first()?.signal || signal>self.points.last()?.signal {
            return None;
        }
        for p in self.points.windows(2) {
            if signal<=p[1].signal {
                let f=(signal-p[0].signal)/(p[1].signal-p[0].signal);
                let value=p[0].ppfd+f*(p[1].ppfd-p[0].ppfd);
                return value.is_finite().then_some(value);
            }
        }
        None
    }
    /// The caller must collect genuinely independent observations. Distinct signals guard
    /// against accidental reuse; software cannot independently establish instrument provenance.
    pub fn validate_holdout(&self,holdout:&[ReferencePoint])->Option<f64> {
        if holdout.len()<3 || holdout.iter().any(|p|!p.valid()||p.ppfd<=0.0||
            self.points.iter().any(|t|t.signal==p.signal)) ||
            holdout.iter().enumerate().any(|(i,p)|holdout[..i].iter().any(|q|q.signal==p.signal)) {
            return None;
        }
        let mut max:f64=0.0;
        for p in holdout {
            let error=(self.interpolate(p.signal)?-p.ppfd).abs()/p.ppfd*100.0;
            if !error.is_finite(){return None;}
            max=max.max(error);
        }
        Some(max)
    }
}

#[derive(Debug,Clone)]
pub struct CalibrationProfile {
    setup:SetupKey,
    correction:SpectralCorrection,
    curve:CalibrationCurve,
    pub max_holdout_error_percent:f64,
}
impl CalibrationProfile {
    pub fn new(setup:SetupKey, correction:SpectralCorrection, curve:CalibrationCurve,
               holdout:&[ReferencePoint], max_allowed_percent:f64)->Option<Self> {
        if !setup.valid() || !max_allowed_percent.is_finite() || max_allowed_percent<=0.0 || max_allowed_percent>100.0 ||
            correction.matrix.iter().flatten().chain(correction.signal_weights.iter()).any(|x|!x.is_finite()) {
            return None;
        }
        let error=curve.validate_holdout(holdout)?;
        if error>max_allowed_percent { return None; }
        Some(Self{setup,correction,curve,max_holdout_error_percent:error})
    }
    pub fn estimate_ppfd(&self,setup:&SetupKey,raw:RawSample)->Option<f64> {
        if setup!=&self.setup { return None; }
        self.curve.interpolate(self.correction.signal(raw)?)
    }
}
/// Separate optional conversion for independently calibrated lux ONLY. The caller supplies a
/// source-specific, validated lux-per-PPFD ratio; there are intentionally no default factors.
pub fn lux_to_ppfd(lux:f64,validated_lux_per_ppfd:f64)->Option<f64> {
    if !lux.is_finite()||lux<0.0||!validated_lux_per_ppfd.is_finite()||validated_lux_per_ppfd<=0.0 {return None;}
    let ppfd=lux/validated_lux_per_ppfd;
    (ppfd.is_finite()&&ppfd<=100_000.0).then_some(ppfd)
}

/// Optional representative-spectrum estimate. CF is PPFD per lux, not lux per PPFD.
/// This is not a raw camera calibration or an independent reference measurement.
pub fn lux_to_ppfd_with_cf(lux: f64, cf: f64) -> Option<f64> {
    if !lux.is_finite() || lux < 0.0 || !cf.is_finite() || cf <= 0.0 { return None; }
    let ppfd = lux * cf;
    (ppfd.is_finite() && ppfd <= 100_000.0 && (lux == 0.0 || ppfd > 0.0)).then_some(ppfd)
}

#[cfg(test)]
mod tests {
    use super::*;
    fn raw()->RawSample{RawSample{dn:[500.0,400.0,600.0,500.0],black_dn:[0.0;4],white_dn:1000.0}}
    fn key()->SetupKey{SetupKey{device:"synthetic phone".into(),camera:"0".into(),fixture:"synthetic fixture".into(),diffuser:"test diffuser".into(),iso:100,exposure_ns:10_000_000}}
    fn correction()->SpectralCorrection{SpectralCorrection{matrix:[[1.,0.,0.],[0.,1.,0.],[0.,0.,1.]],signal_weights:[0.,1.,0.]}}
    fn points()->Vec<ReferencePoint>{(0..=20).map(|i|ReferencePoint{signal:i as f64/20.0,ppfd:i as f64*50.0}).collect()}
    fn holdout()->Vec<ReferencePoint>{vec![ReferencePoint{signal:0.125,ppfd:125.},ReferencePoint{signal:0.375,ppfd:375.},ReferencePoint{signal:0.625,ppfd:625.}]}
    #[test] fn black_and_cfa_average(){assert_eq!(raw_to_linear_rgb(raw()),Some([0.5,0.5,0.5]));}
    #[test] fn rejects_clipping_and_nonfinite(){
        let mut r=raw();r.dn[0]=1000.;assert!(raw_to_linear_rgb(r).is_none());
        r.dn[0]=f64::NAN;assert!(raw_to_linear_rgb(r).is_none());
    }
    #[test] fn signal_is_not_lux(){assert_eq!(correction().signal(raw()),Some(0.5));}
    #[test] fn no_extrapolation(){
        let c=CalibrationCurve::new(points()).unwrap();assert_eq!(c.interpolate(0.5),Some(500.0));assert_eq!(c.interpolate(-0.1),None);assert_eq!(c.interpolate(1.1),None);
    }
    #[test] fn rejects_invalid_training(){
        assert!(CalibrationCurve::new(points()[..19].to_vec()).is_none());
        let mut p=points();p[5].signal=p[4].signal;assert!(CalibrationCurve::new(p).is_none());
    }
    #[test] fn separate_holdout_and_profile_scope(){
        let c=CalibrationCurve::new(points()).unwrap();
        assert!(c.validate_holdout(&points()[..3]).is_none());
        let p=CalibrationProfile::new(key(),correction(),c,&holdout(),1.0).unwrap();
        assert_eq!(p.estimate_ppfd(&key(),raw()),Some(500.0));
        let mut k=key();k.diffuser="another".into();assert!(p.estimate_ppfd(&k,raw()).is_none());
    }
    #[test] fn rejects_poor_holdout(){
        let mut h=holdout();h[0].ppfd=500.;
        assert!(CalibrationProfile::new(key(),correction(),CalibrationCurve::new(points()).unwrap(),&h,1.0).is_none());
    }
    #[test] fn factor_multiplication_estimate(){
        assert!((lux_to_ppfd_with_cf(30000.0,0.0185).unwrap()-555.0).abs()<1e-9);
        assert!((lux_to_ppfd_with_cf(30000.0,0.014).unwrap()-420.0).abs()<1e-9);
        assert_eq!(lux_to_ppfd_with_cf(100.0,0.0),None);
        assert_eq!(lux_to_ppfd_with_cf(-1.0,0.014),None);
        assert_eq!(lux_to_ppfd_with_cf(f64::MAX,2.0),None);
    }
    #[test] fn explicit_lux_ratio_only(){assert_eq!(lux_to_ppfd(10000.0,50.0),Some(200.0));assert_eq!(lux_to_ppfd(10000.0,0.0),None);}
}
