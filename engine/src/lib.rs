pub mod raw_calibration;
use std::ffi::c_void;
pub fn calibrated(raw: f64, factor: f64) -> Option<f64> {
    if !raw.is_finite() || raw < 0.0 || !factor.is_finite() || !(0.1..=10.0).contains(&factor) {
        return None;
    }
    let result = raw * factor;
    result.is_finite().then_some(result)
}
pub fn minutes_between(on: i32, off: i32) -> Option<i32> {
    if !(0..1440).contains(&on) || !(0..1440).contains(&off) || on == off { return None; }
    Some((off-on).rem_euclid(1440))
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_tech_hcgt_growmeter_MeterMath_calibrateNative(
    _env: *mut c_void, _class: *mut c_void, raw: f64, factor: f64) -> f64 {
    calibrated(raw,factor).unwrap_or(f64::NAN)
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_tech_hcgt_growmeter_MeterMath_durationNative(
    _env: *mut c_void, _class: *mut c_void, on: i32, off: i32) -> i32 {
    minutes_between(on,off).unwrap_or(-1)
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test] fn measured() { assert_eq!(calibrated(2500.0,1.2),Some(3000.0)); }
    #[test] fn darkness() { assert_eq!(calibrated(0.0,1.0),Some(0.0)); }
    #[test] fn negative_invalid() { assert_eq!(calibrated(-1.0,1.0),None); }
    #[test] fn nan_invalid() { assert_eq!(calibrated(f64::NAN,1.0),None); }
    #[test] fn inf_invalid() { assert_eq!(calibrated(f64::INFINITY,1.0),None); }
    #[test] fn factor_bounds() { assert_eq!(calibrated(100.0,0.1),Some(10.0));assert_eq!(calibrated(100.0,10.0),Some(1000.0));assert_eq!(calibrated(100.0,10.1),None);assert_eq!(calibrated(100.0,0.0),None); }
    #[test] fn overflow_invalid() { assert_eq!(calibrated(f64::MAX,10.0),None); }
    #[test] fn same_day() { assert_eq!(minutes_between(480,960),Some(480)); }
    #[test] fn overnight() { assert_eq!(minutes_between(1320,360),Some(480)); }
    #[test] fn same_time() { assert_eq!(minutes_between(0,0),None); }
    #[test] fn out_of_range() { assert_eq!(minutes_between(-1,0),None);assert_eq!(minutes_between(0,1440),None); }
    #[test] fn boundary_minute() { assert_eq!(minutes_between(1439,0),Some(1)); }
    #[test] fn jni_calibration() { assert_eq!(Java_tech_hcgt_growmeter_MeterMath_calibrateNative(std::ptr::null_mut(),std::ptr::null_mut(),100.0,2.0),200.0); }
    #[test] fn jni_duration() { assert_eq!(Java_tech_hcgt_growmeter_MeterMath_durationNative(std::ptr::null_mut(),std::ptr::null_mut(),1439,0),1); }
}
