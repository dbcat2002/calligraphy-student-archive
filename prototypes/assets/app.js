// ============================================================
// 中老年硬笔书法学员档案系统 - 原型公共脚本
// ============================================================

// 当前角色（admin / supervisor / teacher）
const CURRENT_ROLE = localStorage.getItem('proto_role') || 'admin';

const ROLE_INFO = {
  admin: { name: '李管理员', role: '管理员', color: 'admin', avatar: '李', team: '系统管理' },
  supervisor: { name: '王主管', role: '训练营主管', color: 'supervisor', avatar: '王', team: '训练营' },
  teacher: { name: '陈班主任', role: '训练营班主任', color: 'teacher', avatar: '陈', team: '训练营' }
};

function setRole(role) {
  localStorage.setItem('proto_role', role);
  location.reload();
}

// 渲染侧边栏
function renderSidebar(activeKey) {
  const role = CURRENT_ROLE;
  const isAdmin = role === 'admin';
  const isSupervisor = role === 'supervisor';

  const menus = [
    { group: '工作台', items: [
      { key: 'dashboard', icon: '📊', label: '工作台', href: 'dashboard.html' },
    ]},
    { group: '学员', items: [
      { key: 'student-list', icon: '👥', label: '学员列表', href: 'student-list.html' },
      { key: 'student-import', icon: '📥', label: '学员导入', href: 'student-import.html' },
      { key: 'student-unassigned', icon: '📦', label: '待分配池', href: 'student-unassigned.html', badge: isSupervisor ? '23' : null, hidden: !(isAdmin || isSupervisor) },
    ]},
    { group: '流转', items: [
      { key: 'transfer-pending', icon: '📨', label: '待我接收', href: 'transfer-pending.html', badge: '3' },
      { key: 'transfer-initiated', icon: '📤', label: '我发起的', href: 'transfer-initiated.html' },
      { key: 'transfer-list', icon: '📋', label: '流转列表', href: 'transfer-list.html' },
    ]},
    { group: '聊天', items: [
      { key: 'chat-import', icon: '💬', label: '聊天记录导入', href: 'chat-import.html' },
    ]},
    { group: '业务', items: [
      { key: 'order-list', icon: '💰', label: '订单', href: 'order-list.html' },
      { key: 'opportunity-list', icon: '🎯', label: '商机', href: 'opportunity-list.html' },
    ]},
  ];

  if (isAdmin || isSupervisor) {
    menus.push({ group: '组织', items: [
      { key: 'system-team', icon: '🏢', label: '团队管理', href: 'system-team.html', hidden: !isAdmin },
      { key: 'system-supervisor', icon: '🔗', label: '主管成员关系', href: 'system-supervisor.html' },
      { key: 'system-grant', icon: '🔐', label: '数据授权', href: 'system-grant.html' },
    ]});
  }

  if (isAdmin) {
    menus.push({ group: '系统', items: [
      { key: 'system-employee', icon: '👤', label: '员工管理', href: 'system-employee.html' },
      { key: 'system-role', icon: '🎭', label: '角色管理', href: 'system-role.html' },
      { key: 'system-permission', icon: '🛡️', label: '权限分配', href: 'system-permission.html' },
    ]});
  }

  menus.push({ group: '审计', items: [
    { key: 'log-operation', icon: '📜', label: '操作日志', href: 'log-operation.html' },
  ]});

  let html = `
    <div class="logo">
      <div class="logo-icon">墨</div>
      <div class="logo-text">学员档案系统<small>中老年硬笔书法 · v1.0</small></div>
    </div>
    <div class="menu">`;

  menus.forEach(g => {
    const visibleItems = g.items.filter(i => !i.hidden);
    if (!visibleItems.length) return;
    html += `<div class="menu-group"><div class="menu-title">${g.group}</div>`;
    visibleItems.forEach(item => {
      const cls = item.key === activeKey ? 'menu-item active' : 'menu-item';
      const badge = item.badge ? `<span class="badge">${item.badge}</span>` : '';
      html += `<a href="${item.href}" class="${cls}"><span class="icon">${item.icon}</span><span>${item.label}</span>${badge}</a>`;
    });
    html += `</div>`;
  });

  html += `</div>`;
  return html;
}

// 渲染顶栏
function renderHeader(breadcrumb) {
  const r = ROLE_INFO[CURRENT_ROLE];
  return `
    <div class="breadcrumb">${breadcrumb}</div>
    <div class="role-switch">
      <span class="text-sm text-muted">🎭 切换视角：</span>
      <select onchange="setRole(this.value)">
        <option value="admin" ${CURRENT_ROLE==='admin'?'selected':''}>👤 管理员视角</option>
        <option value="supervisor" ${CURRENT_ROLE==='supervisor'?'selected':''}>👥 主管视角</option>
        <option value="teacher" ${CURRENT_ROLE==='teacher'?'selected':''}>🧑‍🏫 班主任视角</option>
      </select>
    </div>
    <div class="user-chip">
      <div class="avatar">${r.avatar}</div>
      <div>
        <div style="font-size:12.5px;font-weight:500">${r.name}</div>
      </div>
    </div>`;
}

// 注入页面骨架（侧边栏 + 顶栏）
function mountLayout({ active, breadcrumb }) {
  document.addEventListener('DOMContentLoaded', () => {
    const sb = document.getElementById('sidebar');
    if (sb) sb.innerHTML = renderSidebar(active);
    const hd = document.getElementById('header');
    if (hd) hd.innerHTML = renderHeader(breadcrumb);
  });
}
