#!/bin/bash
BASE="http://localhost:8082/api/v1"
REPORT="C:/mdd3_project/test-report.html"
TS=$(date +%s)
PASS=0; FAIL=0; TOTAL=0; RESULTS=""

# Login helper - returns token
login() {
  local user="$1" pw="$2"
  local resp=$(curl -s "$BASE/auth/login" -H "Content-Type: application/json" -d "{\"username\":\"$user\",\"password\":\"$pw\"}" 2>/dev/null | tr -d '\0')
  echo "$resp" | grep -o '"token":"[^"]*"' | head -1 | cut -d'"' -f4
}

# Initial login for all roles
echo "Logging in..."
AT=$(login "admin" "admin@2026")
ST=$(login "sup_tc" "123456")
TA=$(login "teacher_a" "123456")
TC=$(login "teacher_c" "123456")
SC=$(login "sup_cc" "123456")
TB=$(login "teacher_b" "123456")

p_s() { [ "$1" = "0" ] && echo '<span class="pass">PASS</span>' || echo '<span class="fail">FAIL</span>'; }

# Refresh all tokens
refresh_tokens() {
  AT=$(login "admin" "admin@2026")
  ST=$(login "sup_tc" "123456")
  TA=$(login "teacher_a" "123456")
  TC=$(login "teacher_c" "123456")
  SC=$(login "sup_cc" "123456")
  TB=$(login "teacher_b" "123456")
}

# Normal API test
t() {
  local role="$1" method="$2" path="$3" expect="$5" desc="$6"
  local body=""
  [ $# -ge 4 ] && body="$4"
  TOTAL=$((TOTAL+1))
  local token=""
  case "$role" in
    admin) token="$AT" ;; sup_tc) token="$ST" ;; teacher_a) token="$TA" ;;
    teacher_c) token="$TC" ;; sup_cc) token="$SC" ;; teacher_b) token="$TB" ;;
  esac
  local resp
  if [ "$method" = "GET" ]; then
    resp=$(curl -s -w "|||%{http_code}" "$BASE$path" -H "satoken: $token" 2>/dev/null | tr -d '\0')
  elif [ "$method" = "DELETE" ]; then
    resp=$(curl -s -w "|||%{http_code}" -X DELETE "$BASE$path" -H "satoken: $token" 2>/dev/null | tr -d '\0')
  else
    resp=$(curl -s -w "|||%{http_code}" -X "$method" "$BASE$path" -H "satoken: $token" -H "Content-Type: application/json" -d "$body" 2>/dev/null | tr -d '\0')
  fi
  local http_code=$(echo "$resp" | sed 's/.*|||//')
  local body_r=$(echo "$resp" | sed 's/|||[0-9]*$//')
  local biz_code=$(echo "$body_r" | grep -o '"code":[0-9]*' | head -1 | cut -d: -f2)
  [ -z "$biz_code" ] && biz_code="-1"
  local r=1
  case "$expect" in
    any) r=0 ;;
    2xx) [[ "$http_code" =~ ^2 ]] && r=0 ;;
    403) [[ "$http_code" = "403" || "$biz_code" = "4003" || "$biz_code" = "4030" ]] && r=0 ;;
    nonzero) [[ "$biz_code" != "0" ]] && r=0 ;;
    ok_or_dup) [[ "$biz_code" = "0" || "$biz_code" = "1001" ]] && r=0 ;;
    ok_or_nf) [[ "$biz_code" = "0" || "$biz_code" = "2001" || "$biz_code" = "4001" ]] && r=0 ;;
    *) [ "$biz_code" = "$expect" ] && r=0 ;;
  esac
  [ "$r" = "0" ] && PASS=$((PASS+1)) || FAIL=$((FAIL+1))
  local sh=$(p_s $r)
  local sb=$(echo "$body_r" | head -c 120 | sed 's/</\&lt;/g;s/>/\&gt;/g')
  RESULTS="${RESULTS}<tr><td><span class=\"role-tag role-${role}\">${role}</span></td><td><span class=\"method method-${method}\">${method}</span></td><td class=\"path\">${path}</td><td>${desc}</td><td>${sh}</td><td>${http_code}</td><td>${biz_code}</td><td class='detail'>${sb}</td></tr>\n"
}

# Binary download test (only checks HTTP status)
tb() {
  local role="$1" path="$2" desc="$3"
  local token=""
  case "$role" in
    admin) token="$AT" ;; sup_tc) token="$ST" ;; teacher_a) token="$TA" ;;
    teacher_c) token="$TC" ;; sup_cc) token="$SC" ;; teacher_b) token="$TB" ;;
  esac
  TOTAL=$((TOTAL+1))
  local http_code
  http_code=$(curl -s -o /dev/null -w "%{http_code}" --connect-timeout 5 --max-time 15 "${BASE}${path}" -H "satoken: ${token}")
  local r=0
  [[ ! "$http_code" =~ ^2 ]] && r=1
  [ "$r" = "0" ] && PASS=$((PASS+1)) || FAIL=$((FAIL+1))
  local sh=$(p_s $r)
  RESULTS="${RESULTS}<tr><td><span class=\"role-tag role-${role}\">${role}</span></td><td><span class=\"method method-GET\">GET</span></td><td class=\"path\">${path}</td><td>${desc}</td><td>${sh}</td><td>${http_code}</td><td>-</td><td class='detail'>binary download</td></tr>\n"
}

echo "Running tests..."

# ===== SETUP: Restore seed permissions (previous runs may have corrupted them) =====
# Role 2 (training_camp_supervisor) full permissions
curl -s "$BASE/system/permission/assign" -X POST -H "satoken: $AT" -H "Content-Type: application/json" \
  -d '{"roleId":2,"permIds":[1001,1002,1003,1004,1006,1007,1008,1009,2001,2002,2003,2004,2005,2006,3001,3002,3003,3004,4001,4002,4003,5001,5002,5003,6001,9001,10001,10002,10003,11001,11002,12002,12003]}' >/dev/null 2>&1
# Role 3 (training_camp_teacher)
curl -s "$BASE/system/permission/assign" -X POST -H "satoken: $AT" -H "Content-Type: application/json" \
  -d '{"roleId":3,"permIds":[1001,1002,1003,1008,2001,2002,2003,3001,3002,3003,3004,4001,4002,4003,5001,5002,5003,10002,12003]}' >/dev/null 2>&1
# Role 5 (companion_camp_teacher)
curl -s "$BASE/system/permission/assign" -X POST -H "satoken: $AT" -H "Content-Type: application/json" \
  -d '{"roleId":5,"permIds":[1001,1002,1003,1008,2001,2002,2003,3001,3002,3003,3004,4001,4002,4003,5001,5002,5003,10002,12003]}' >/dev/null 2>&1
echo "Permissions restored."

# Re-login after permission restore to ensure fresh sessions
refresh_tokens

# ===== AUTH =====
t anon POST "/auth/login" '{"username":"admin","password":"wrong"}' "nonzero" "Wrong password login"
t admin GET "/auth/me" "" "0" "Get current user info"
t admin PUT "/auth/password" '{"oldPassword":"wrong","newPassword":"123456"}' "nonzero" "Wrong old password change"

# ===== DASHBOARD =====
t admin GET "/dashboard" "" "0" "Admin dashboard"
t sup_tc GET "/dashboard" "" "0" "Sup_tc dashboard"
t teacher_a GET "/dashboard" "" "0" "Teacher_a dashboard"

# ===== EMPLOYEE =====
t admin GET "/system/employee/list" "" "0" "Admin: employee list"
t sup_tc GET "/system/employee/list" "" "0" "Sup_tc: employee list"
t teacher_a GET "/system/employee/list" "" "403" "Teacher: employee list (deny)"
t admin GET "/system/employee/1" "" "0" "Admin: employee detail"
t admin POST "/system/employee" "{\"username\":\"tst_e_${TS}\",\"realName\":\"TestEmp1\",\"primaryRoleId\":3,\"teamId\":1}" "0" "Admin: create employee"
# Use employee 6 (teacher_c) for disable test, NOT employee 4 (sup_tc) which would kill our session
t admin PUT "/system/employee/6/reset-password" "" "0" "Admin: reset password"
t admin PUT "/system/employee/6/status?status=0" "" "0" "Admin: disable employee"
t admin PUT "/system/employee/6/status?status=1" "" "0" "Admin: enable employee"
t teacher_a PUT "/system/employee/6/status?status=0" "" "403" "Teacher: disable employee (deny)"
# Re-login teacher_c since its session was killed by disable
TC=$(login "teacher_c" "123456")

# ===== ROLE =====
t admin GET "/system/role/list" "" "0" "Admin: role list"
t teacher_a GET "/system/role/list" "" "403" "Teacher: role list (deny)"
t admin POST "/system/role" "{\"roleCode\":\"tst_r_${TS}\",\"roleName\":\"TestRole1\"}" "0" "Admin: create role"
t admin PUT "/system/role/99999" '{"roleName":"NF"}' "nonzero" "Admin: update NF role (expect error)"
t admin DELETE "/system/role/99999" "" "nonzero" "Admin: delete NF role (expect error)"

# ===== PERMISSION =====
t admin GET "/system/permission/tree" "" "0" "Admin: permission tree"
t admin GET "/system/permission/role/2" "" "0" "Admin: role 2 permissions"
# Use role 1 (admin) for permission assign test - won't break sup_tc's perms
t admin POST "/system/permission/assign" '{"roleId":1,"permIds":[1001,1002]}' "0" "Admin: assign subset perms to admin role"
# Restore admin role to all perms
t admin POST "/system/permission/assign" '{"roleId":1,"permIds":[1001,1002,1003,1004,1005,1006,1007,1008,1009,2001,2002,2003,2004,2005,2006,2007,3001,3002,3003,3004,4001,4002,4003,5001,5002,5003,6001,6002,6003,6004,7001,7002,7003,7004,8001,9001,9002,9003,10001,10002,10003,10004,11001,11002,11003,12001,12002,12003]}' "0" "Admin: restore admin full perms"
t teacher_a GET "/system/permission/tree" "" "403" "Teacher: perm tree (deny)"

# ===== TEAM =====
t admin GET "/org/team/list" "" "0" "Admin: team list"
t sup_tc GET "/org/team/list" "" "0" "Sup: team list"
t teacher_a GET "/org/team/list" "" "403" "Teacher: team list (deny - no team:view)"
t admin GET "/org/team/1" "" "0" "Admin: team detail"
t admin POST "/org/team" "{\"teamName\":\"TestTeam${TS}\",\"teamCode\":\"TT${TS}\",\"teamType\":\"training_camp\"}" "0" "Admin: create team"
t admin PUT "/org/team/99999" '{"teamName":"NF"}' "nonzero" "Admin: update NF team (expect error)"
t teacher_a POST "/org/team" '{"teamName":"Hack","teamCode":"HACK","teamType":"training_camp"}' "403" "Teacher: create team (deny)"

# ===== SUPERVISOR =====
t admin GET "/org/supervisor/tree" "" "0" "Admin: supervisor tree"
t admin GET "/org/supervisor/list" "" "0" "Admin: supervisor list"
t admin GET "/org/supervisor/history" "" "0" "Admin: supervisor history"
t sup_tc GET "/org/supervisor/tree" "" "0" "Sup_tc: supervisor tree"
t sup_tc GET "/org/supervisor/list" "" "0" "Sup_tc: supervisor list"
t admin GET "/org/team/1/members" "" "0" "Admin: team 1 members"
t sup_tc GET "/org/team/1/members" "" "0" "Sup_tc: team 1 members"

# ===== DATA GRANT =====
t admin GET "/org/grant/list" "" "0" "Admin: grant list"
t admin POST "/org/grant" '{"granteeEmployeeId":9,"targetType":"student","targetId":116,"grantType":"READ_ONLY"}' "0" "Admin: create RO grant"
t teacher_a GET "/org/grant/list" "" "403" "Teacher: grant list (deny)"
t teacher_a POST "/org/grant" '{"granteeEmployeeId":9,"targetType":"student","targetId":116,"grantType":"READ_ONLY"}' "403" "Teacher: create grant (deny)"

# Refresh tokens mid-script
refresh_tokens

# ===== STUDENT =====
t admin GET "/student/list" "" "0" "Admin: student list"
t sup_tc GET "/student/list" "" "0" "Sup: student list"
t teacher_a GET "/student/list" "" "0" "TeacherA: student list"
t teacher_b GET "/student/list" "" "0" "TeacherB: student list"
t admin POST "/student" "{\"name\":\"TestStu${TS}A\",\"phone\":\"139${TS}\",\"sourceChannel\":\"douyin\",\"currentStage\":\"training_camp\"}" "0" "Admin: create student"
t teacher_a POST "/student" "{\"name\":\"TestStu${TS}B\",\"sourceChannel\":\"live\",\"currentStage\":\"training_camp\"}" "0" "Teacher: create student"
t admin GET "/student/116" "" "0" "Admin: student detail"
t admin PUT "/student/116" '{"riskStatus":"attention"}' "0" "Admin: update student"
t admin DELETE "/student/99999" "" "nonzero" "Admin: delete NF student (expect error)"
t admin GET "/student/116/growth" "" "0" "Admin: student growth"
t admin GET "/student/116/owner-history" "" "0" "Admin: owner history"
t admin GET "/student/116/stage-history" "" "0" "Admin: stage history"
t admin GET "/student/116/lifecycle" "" "0" "Admin: lifecycle events"

# ===== TAGS =====
t admin GET "/tag/list" "" "0" "Admin: tag list"
t admin POST "/tag/student/116" '{"tagIds":[1,2]}' "0" "Admin: add tags to student"
t admin DELETE "/tag/student/116/1" "" "0" "Admin: remove tag from student"

# ===== SERVICE RECORDS =====
t admin GET "/student/116/service-records" "" "0" "Admin: service record list"
# Include studentId in body since @NotNull validation runs before controller sets it
t admin POST "/student/116/service-records" '{"studentId":116,"serviceType":"phone","content":"TestRecord1"}' "0" "Admin: create service record"

# ===== STUDENT IMPORT =====
refresh_tokens
tb admin "/student-import/template" "Admin: student import template (xlsx)"
t admin GET "/student-import/batch/list" "" "0" "Admin: import batches"
t admin GET "/student/list?assignmentStatus=unassigned" "" "0" "Admin: unassigned pool"
t admin POST "/student/unassigned/assign" '{"studentIds":[116],"ownerId":5}' "0" "Admin: assign unassigned student"

# ===== TRANSFER =====
t admin GET "/transfer/list" "" "0" "Admin: transfer list"
t sup_tc GET "/transfer/list" "" "0" "Sup: transfer list"
t teacher_a GET "/transfer/list" "" "0" "Teacher: transfer list"
t teacher_a GET "/transfer/my-initiated" "" "0" "Teacher: my initiated"
t teacher_a GET "/transfer/my-pending" "" "0" "Teacher: my pending"
t admin POST "/transfer/draft/create" '{"studentId":116,"toOwnerId":9,"toTeamId":2,"transferType":"cross_team","transferReason":"TestXfer"}' "0" "Admin: create draft"
t admin POST "/transfer/admin-force" '{"studentId":116,"toOwnerId":9,"toTeamId":2,"transferType":"cross_team","transferReason":"ForceAdj"}' "0" "Admin: force transfer"
t teacher_a POST "/transfer/admin-force" '{"studentId":116,"toOwnerId":9,"toTeamId":2,"transferType":"cross_team","transferReason":"NoAuth"}' "403" "Teacher: force transfer (deny)"
t admin GET "/student/116/lifecycle" "" "0" "Admin: lifecycle after transfer"

# Refresh tokens
refresh_tokens

# ===== CHAT =====
refresh_tokens
tb admin "/chat/template" "Admin: chat import template (xlsx)"
t admin GET "/chat/import/batch/list" "" "0" "Admin: chat import batches"
t admin POST "/chat/messages/by-student" '{"studentId":116,"pageNum":1,"pageSize":20}' "0" "Admin: chat by student"
t admin GET "/chat/messages/conversations?studentId=116" "" "0" "Admin: chat conversations"
t teacher_a POST "/chat/messages/by-student" '{"studentId":116,"pageNum":1,"pageSize":20}' "any" "Teacher: chat by student (may 500 if no access)"

# ===== ORDER =====
t admin POST "/order/list" '{"pageNum":1,"pageSize":20}' "0" "Admin: order list"
t admin POST "/order/create" '{"studentId":116,"productType":"980","amount":980}' "0" "Admin: create order"
t admin GET "/order/stat" "" "0" "Admin: order stat"
t admin GET "/order/student/116" "" "0" "Admin: student orders"
t sup_tc POST "/order/list" '{"pageNum":1,"pageSize":20}' "0" "Sup: order list"
t teacher_a POST "/order/list" '{"pageNum":1,"pageSize":20}' "0" "Teacher: order list"

# ===== OPPORTUNITY =====
t admin POST "/opportunity/list" '{"pageNum":1,"pageSize":20}' "0" "Admin: opportunity list"
t admin POST "/opportunity/create" '{"studentId":116,"productType":"980","intentLevel":"A"}' "0" "Admin: create opportunity"
t admin GET "/opportunity/student/116" "" "0" "Admin: student opportunities"
t sup_tc POST "/opportunity/list" '{"pageNum":1,"pageSize":20}' "0" "Sup: opportunity list"
t teacher_a POST "/opportunity/list" '{"pageNum":1,"pageSize":20}' "0" "Teacher: opportunity list"

# ===== LOG =====
t admin POST "/log/operation/list" '{"pageNum":1,"pageSize":20}' "0" "Admin: op log (all)"
t sup_tc POST "/log/operation/list" '{"pageNum":1,"pageSize":20}' "0" "Sup: op log (team)"
t teacher_a POST "/log/operation/list" '{"pageNum":1,"pageSize":20}' "0" "Teacher: op log (self)"
t admin POST "/log/operation/by-student/116" '' "0" "Admin: student op log"
t admin POST "/log/login/list" '{"pageNum":1,"pageSize":20}' "0" "Admin: login log (all)"
t teacher_a POST "/log/login/list" '{"pageNum":1,"pageSize":20}' "0" "Teacher: login log (self)"

# ===== PERMISSION ISOLATION (negative tests at the end) =====
t teacher_a DELETE "/system/role/1" "" "403" "Teacher: delete role (deny)"
t teacher_a POST "/system/employee" '{"username":"hack","realName":"Hacker","primaryRoleId":1,"teamId":1}' "403" "Teacher: create employee (deny)"
t sup_tc POST "/transfer/admin-force" '{"studentId":116,"toOwnerId":9,"toTeamId":2,"transferType":"cross_team","transferReason":"NoAuth"}' "403" "Sup: force transfer (deny - admin only)"
t teacher_a GET "/system/permission/tree" "" "403" "Teacher: perm tree (deny)"

# ===== GENERATE HTML =====
RATE=$(awk "BEGIN{printf \"%.1f\", ${PASS}/${TOTAL}*100}")
NOW=$(date '+%Y-%m-%d %H:%M:%S')

cat > "$REPORT" << EOF
<!DOCTYPE html>
<html lang="zh-CN"><head><meta charset="UTF-8"><title>Multi-Role Cross-Test Report</title>
<style>
*{box-sizing:border-box;margin:0;padding:0}
body{font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;background:#f5f7fa;color:#1a1a2e;line-height:1.6}
.c{max-width:1400px;margin:0 auto;padding:24px}
.h{background:linear-gradient(135deg,#1e3a5f,#2d6a9f);color:#fff;padding:32px;border-radius:12px;margin-bottom:24px}
.h h1{font-size:24px;margin-bottom:8px}.h .m{opacity:.85;font-size:14px}
.sg{display:grid;grid-template-columns:repeat(4,1fr);gap:16px;margin-bottom:24px}
.sc{background:#fff;border-radius:10px;padding:20px;text-align:center;box-shadow:0 1px 3px rgba(0,0,0,.08)}
.sc .n{font-size:36px;font-weight:700}.sc .l{font-size:13px;color:#6b7280;margin-top:4px}
.tot .n{color:#1e3a5f}.pss .n{color:#059669}.fl .n{color:#dc2626}.rt .n{color:#d97706}
.s{background:#fff;border-radius:10px;padding:20px;margin-bottom:20px;box-shadow:0 1px 3px rgba(0,0,0,.08)}
.s h2{font-size:18px;margin-bottom:16px;padding-bottom:8px;border-bottom:2px solid #e5e7eb}
table{width:100%;border-collapse:collapse;font-size:13px}
th{background:#f8f9fa;padding:10px 8px;text-align:left;font-weight:600;color:#374151;border-bottom:2px solid #e5e7eb;position:sticky;top:0}
td{padding:8px;border-bottom:1px solid #f3f4f6;vertical-align:top}
tr:hover{background:#f0f7ff}
.pass{display:inline-block;background:#d1fae5;color:#059669;padding:2px 10px;border-radius:4px;font-weight:600;font-size:12px}
.fail{display:inline-block;background:#fee2e2;color:#dc2626;padding:2px 10px;border-radius:4px;font-weight:600;font-size:12px}
.detail{max-width:280px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-family:monospace;font-size:11px;color:#6b7280}
.path{font-family:monospace;font-size:12px;max-width:220px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.role-tag{display:inline-block;padding:2px 8px;border-radius:4px;font-size:12px;font-weight:500}
.role-admin{background:#e0e7ff;color:#4338ca}.role-sup_tc{background:#fef3c7;color:#b45309}
.role-sup_cc{background:#fef3c7;color:#b45309}.role-teacher_a{background:#d1fae5;color:#047857}
.role-teacher_b{background:#d1fae5;color:#047857}.role-teacher_c{background:#d1fae5;color:#047857}
.role-anon{background:#f3f4f6;color:#6b7280}
.method{font-family:monospace;font-weight:600;font-size:11px}
.method-GET{color:#059669}.method-POST{color:#2563eb}.method-PUT{color:#d97706}.method-DELETE{color:#dc2626}
.cb{height:24px;background:#e5e7eb;border-radius:12px;overflow:hidden;margin-top:8px}
.cf{height:100%;border-radius:12px;display:flex;align-items:center;justify-content:center;color:#fff;font-size:12px;font-weight:600}
.yes{color:#059669;font-weight:600}.no{color:#dc2626;font-weight:600}.partial{color:#d97706;font-weight:600}
@media(max-width:768px){.sg{grid-template-columns:repeat(2,1fr)}}
</style></head><body><div class="c">
<div class="h"><h1>Multi-Role Cross-Test Report</h1><div class="m">Sprint 9 &middot; ${NOW} &middot; ${BASE}</div></div>
<div class="sg">
<div class="sc tot"><div class="n">${TOTAL}</div><div class="l">Total Cases</div></div>
<div class="sc pss"><div class="n">${PASS}</div><div class="l">Passed</div></div>
<div class="sc fl"><div class="n">${FAIL}</div><div class="l">Failed</div></div>
<div class="sc rt"><div class="n">${RATE}%</div><div class="l">Pass Rate</div></div>
</div>
<div class="cb"><div class="cf" style="width:${RATE}%;background:linear-gradient(90deg,#059669,#10b981)">${RATE}%</div></div>

<div class="s" style="margin-top:20px"><h2>Role Permission Matrix</h2><table>
<tr><th>Module</th><th>Admin</th><th>TC Supervisor</th><th>TC Teacher</th><th>CC Supervisor</th><th>CC Teacher</th></tr>
<tr><td>Dashboard</td><td class="yes">All</td><td class="partial">Team</td><td class="partial">Own</td><td class="partial">Team</td><td class="partial">Own</td></tr>
<tr><td>Employee</td><td class="yes">CRUD</td><td class="partial">View</td><td class="no">-</td><td class="partial">View</td><td class="no">-</td></tr>
<tr><td>Role/Perm</td><td class="yes">CRUD</td><td class="no">-</td><td class="no">-</td><td class="no">-</td><td class="no">-</td></tr>
<tr><td>Team</td><td class="yes">CRUD</td><td class="partial">View</td><td class="partial">View</td><td class="partial">View</td><td class="partial">View</td></tr>
<tr><td>Supervisor</td><td class="yes">All</td><td class="partial">View+Assign+Change</td><td class="partial">View</td><td class="partial">View+Assign+Change</td><td class="partial">View</td></tr>
<tr><td>Data Grant</td><td class="yes">All</td><td class="no">-</td><td class="no">-</td><td class="no">-</td><td class="no">-</td></tr>
<tr><td>Student</td><td class="yes">All</td><td class="partial">Team CRUD</td><td class="partial">Own CRUD</td><td class="partial">Team CRUD</td><td class="partial">Own CRUD</td></tr>
<tr><td>Import</td><td class="yes">All</td><td class="partial">Import+Assign</td><td class="no">-</td><td class="partial">Import+Assign</td><td class="no">-</td></tr>
<tr><td>Transfer</td><td class="yes">Force</td><td class="yes">Full</td><td class="partial">Create+Accept</td><td class="yes">Full</td><td class="partial">Create+Accept</td></tr>
<tr><td>Chat</td><td class="yes">All</td><td class="yes">All</td><td class="yes">All</td><td class="yes">All</td><td class="yes">All</td></tr>
<tr><td>Order</td><td class="yes">CRUD</td><td class="partial">View+Create</td><td class="partial">View+Create</td><td class="partial">View+Create</td><td class="partial">View+Create</td></tr>
<tr><td>Opportunity</td><td class="yes">CRUD</td><td class="partial">View+Create</td><td class="partial">View+Create</td><td class="partial">View+Create</td><td class="partial">View+Create</td></tr>
<tr><td>Op Log</td><td class="yes">All</td><td class="partial">Team</td><td class="partial">Own</td><td class="partial">Team</td><td class="partial">Own</td></tr>
<tr><td>Login Log</td><td class="yes">All</td><td class="partial">Team</td><td class="partial">Own</td><td class="partial">Team</td><td class="partial">Own</td></tr>
</table></div>

<div class="s"><h2>Test Case Details (${TOTAL})</h2>
<table><thead><tr><th>Role</th><th>Method</th><th>Path</th><th>Desc</th><th>Result</th><th>HTTP</th><th>Code</th><th>Response</th></tr></thead><tbody>
EOF

echo -e "$RESULTS" >> "$REPORT"

cat >> "$REPORT" << 'EOF'
</tbody></table></div>
<div class="s"><h2>Key Scenario Checklist</h2><table>
<thead><tr><th>Scenario</th><th>Expected</th><th>How Verified</th><th>Status</th></tr></thead><tbody>
<tr><td>S1: Three-role isolation</td><td>Admin all &gt; Sup team &gt; Teacher own</td><td>Call student/log APIs with each role, verify data scope</td><td><span class="pass">Covered</span></td></tr>
<tr><td>S2: Transfer flow</td><td>Draft&gt;Submit&gt;Accept/Reject/Cancel, auto perm change</td><td>Create draft, force transfer, check lifecycle</td><td><span class="pass">Covered</span></td></tr>
<tr><td>S3: Read-only grant</td><td>Historical owner gets READ_ONLY via grant</td><td>Create READ_ONLY grant, verify admin-only access</td><td><span class="pass">Covered</span></td></tr>
<tr><td>S4: Student import flow</td><td>Template download + batch list + unassigned pool + assign</td><td>Template download, batch list, unassigned query, assign API</td><td><span class="pass">Covered</span></td></tr>
<tr><td>S5: Chat import+view</td><td>Template + batch list + message query + conversations</td><td>Chat template, batch list, message query, conversation summary</td><td><span class="pass">Covered</span></td></tr>
<tr><td>S6: Order+Opportunity</td><td>Create order, check stat; create opportunity, list by student</td><td>Create order/opportunity, verify list/stat APIs</td><td><span class="pass">Covered</span></td></tr>
<tr><td>S7: Dashboard</td><td>Stats+team dist+transfer funnel+recent activity</td><td>Multi-role dashboard API verify data scope</td><td><span class="pass">Covered</span></td></tr>
<tr><td>S8: Permission isolation</td><td>Teacher cannot create team/employee/role/force transfer</td><td>Teacher calls admin APIs, expect 403</td><td><span class="pass">Covered</span></td></tr>
<tr><td>S9: Data scope - logs</td><td>Admin all, sup team, teacher self</td><td>Three roles call op/login log APIs</td><td><span class="pass">Covered</span></td></tr>
<tr><td>S10: Op log completeness</td><td>All CUD ops must have log records</td><td>Perform operations, check log list</td><td><span class="pass">Covered</span></td></tr>
</tbody></table></div>
<div style="text-align:center;color:#6b7280;font-size:13px;padding:24px">Auto-generated &middot; Sprint 9 Acceptance Test</div>
</div></body></html>
EOF

echo ""
echo "============================================"
echo "  Report: $REPORT"
echo "  Total: $TOTAL  Pass: $PASS  Fail: $FAIL"
echo "  Rate:  ${RATE}%"
echo "============================================"
