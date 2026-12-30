# CallGuard AI: Engineering Test Specification v1.0 (Active Execution Phase)

This document establishes the frozen **v1.0 Test Specification Baseline** for **CallGuard AI**, shifting focus from design documentation to empirical physical-device test execution.

## Core Governance Principle
> **Test specification v1.0 ≠ Audit ready.**
> The document defines the measurement protocol; execution results will expose actual failures, which must be recorded honestly (PASS / FAIL / BLOCKED).

---

## 1. Open Gaps Tracked for Empirical Execution (GAP-01 to GAP-05)
| Gap ID | Area | Required Evidence | Status |
| :--- | :--- | :--- | :--- |
| **GAP-01** | DSP Statistical Validation | Confidence intervals, sample sizes, and WER/CER measurement protocols across physical devices. | OPEN |
| **GAP-02** | Speaker Attribution Benchmark | Turn detection accuracy, overlapping speech handling, and unknown speaker state handling. | OPEN |
| **GAP-03** | ASR Offline Network Verification | Outbound connection inspection, DNS tracking, and strict offline fallback behavior. | OPEN |
| **GAP-04** | Security Threat Model & Attacks | STRIDE threat model, database tampering, and Keystore extraction tests. | OPEN |
| **GAP-05** | Battery & Thermal Profiling | Long-duration consumption limits across low-end and high-end device tiers. | OPEN |

---

## 2. Test Execution Protocol
- No fabricated PASS results. Failures in DSP, FGS, or ASR will be recorded as `FAIL` and trigger architectural remediation.
- Test corpus splitting must prevent data leakage via scenario-level and adversarial separation.
