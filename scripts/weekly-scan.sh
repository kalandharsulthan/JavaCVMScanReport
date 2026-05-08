#!/usr/bin/env bash
# =============================================================================
# weekly-scan.sh — OWASP Dependency-Check CVE scan for todo-api
#
# Usage:
#   export NVD_API_KEY="your-uuid-key"
#   ./scripts/weekly-scan.sh [--fail-on-cvss <score>] [--trivy]
#
# Reports are generated in:
#   target/dependency-check-report/dependency-check-report.html  (open in browser)
#   target/dependency-check-report/dependency-check-report.json  (programmatic)
#   target/dependency-check-report/dependency-check-report.xml   (CI/SIEM)
#
# Get a free NVD API key at:
#   https://nvd.nist.gov/developers/request-an-api-key
# =============================================================================

set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
REPORT_DIR="${PROJECT_ROOT}/target/dependency-check-report"
LOG_DIR="${PROJECT_ROOT}/target/scan-logs"
TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
LOG_FILE="${LOG_DIR}/scan_${TIMESTAMP}.log"
FAIL_ON_CVSS=11
RUN_TRIVY=false

while [[ $# -gt 0 ]]; do
    case $1 in
        --fail-on-cvss)
            FAIL_ON_CVSS="$2"
            shift 2
            ;;
        --trivy)
            RUN_TRIVY=true
            shift
            ;;
        *)
            echo "Unknown argument: $1"
            echo "Usage: $0 [--fail-on-cvss <0-10>] [--trivy]"
            exit 1
            ;;
    esac
done

mkdir -p "${LOG_DIR}"

echo "======================================================"
echo " OWASP Dependency-Check — Weekly CVE Scan"
echo " Project  : ${PROJECT_ROOT}"
echo " Timestamp: ${TIMESTAMP}"
echo " CVSS fail threshold: ${FAIL_ON_CVSS}"
echo " Log file : ${LOG_FILE}"
echo "======================================================"

if [[ -z "${NVD_API_KEY:-}" ]]; then
    echo ""
    echo "WARNING: NVD_API_KEY environment variable is not set."
    echo "  Without an API key the NVD rate-limit is 5 requests per 30 seconds."
    echo "  First-time NVD database download will take 3-8 hours."
    echo "  With a free API key it takes 20-40 minutes."
    echo ""
    echo "  Register at: https://nvd.nist.gov/developers/request-an-api-key"
    echo "  Then: export NVD_API_KEY=\"your-uuid-key\""
    echo ""
    read -r -p "Continue without API key? [y/N] " confirm
    [[ "${confirm}" =~ ^[Yy]$ ]] || { echo "Aborted."; exit 1; }
fi

if ! command -v mvn &>/dev/null; then
    echo "ERROR: Maven (mvn) not found. Install Apache Maven 3.6+ and retry."
    exit 1
fi

echo ""
echo "[1/3] Resolving project dependencies..."
cd "${PROJECT_ROOT}"
mvn dependency:resolve --batch-mode -q 2>&1 | tee -a "${LOG_FILE}"

echo ""
echo "[2/3] Running OWASP Dependency-Check..."
echo "      Note: first run downloads ~700MB of NVD data. Subsequent runs are fast."
echo ""

mvn org.owasp:dependency-check-maven:check \
    --batch-mode \
    -DfailBuildOnCVSS="${FAIL_ON_CVSS}" \
    -DprettyPrint=true \
    -Dformats="HTML,JSON,XML" \
    -DoutputDirectory="${REPORT_DIR}" \
    -DnvdValidForHours=168 \
    -DassemblyAnalyzerEnabled=false \
    -DnodeAnalyzerEnabled=false \
    -DsuppressionFile="${PROJECT_ROOT}/suppression.xml" \
    2>&1 | tee -a "${LOG_FILE}"

OWASP_EXIT=${PIPESTATUS[0]}

if [[ "${RUN_TRIVY}" == "true" ]]; then
    echo ""
    echo "[3/3] Running Trivy filesystem scan..."
    if ! command -v trivy &>/dev/null; then
        echo "WARNING: Trivy not installed. Install via: brew install trivy"
        echo "Skipping Trivy scan."
    else
        TRIVY_DIR="${REPORT_DIR}/trivy"
        mkdir -p "${TRIVY_DIR}"

        trivy fs \
            --scanners vuln \
            --vuln-type library \
            --format table \
            --output "${TRIVY_DIR}/trivy-${TIMESTAMP}.txt" \
            "${PROJECT_ROOT}"

        trivy fs \
            --scanners vuln \
            --vuln-type library \
            --format json \
            --output "${TRIVY_DIR}/trivy-${TIMESTAMP}.json" \
            "${PROJECT_ROOT}"

        echo "Trivy reports: ${TRIVY_DIR}/"
    fi
else
    echo ""
    echo "[3/3] Trivy scan skipped (pass --trivy to enable)."
fi

echo ""
echo "======================================================"
echo " Scan Complete"
echo "======================================================"
echo " Reports location: ${REPORT_DIR}/"
echo "   HTML : dependency-check-report.html  (open in browser)"
echo "   JSON : dependency-check-report.json  (programmatic)"
echo "   XML  : dependency-check-report.xml   (CI / SIEM)"
echo " Full log: ${LOG_FILE}"
echo ""

if command -v jq &>/dev/null && [[ -f "${REPORT_DIR}/dependency-check-report.json" ]]; then
    TOTAL=$(jq '[.dependencies[].vulnerabilities // [] | length] | add // 0' \
            "${REPORT_DIR}/dependency-check-report.json" 2>/dev/null || echo "?")
    CRITICAL=$(jq '[.dependencies[].vulnerabilities // [] | .[] | select((.cvssv3.baseScore // 0) >= 9.0)] | length' \
            "${REPORT_DIR}/dependency-check-report.json" 2>/dev/null || echo "?")
    HIGH=$(jq '[.dependencies[].vulnerabilities // [] | .[] | select((.cvssv3.baseScore // 0) >= 7.0 and (.cvssv3.baseScore // 0) < 9.0)] | length' \
            "${REPORT_DIR}/dependency-check-report.json" 2>/dev/null || echo "?")
    echo " Vulnerability summary:"
    echo "   Total    : ${TOTAL}"
    echo "   CRITICAL : ${CRITICAL}  (CVSS >= 9.0)"
    echo "   HIGH     : ${HIGH}  (CVSS 7.0-8.9)"
fi

echo "======================================================"
echo ""
echo "To view the HTML report: open ${REPORT_DIR}/dependency-check-report.html"
echo ""

exit ${OWASP_EXIT}
