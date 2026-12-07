(() => {
  'use strict';

  // Hold admin Bearer token strictly in memory — never in localStorage or sessionStorage
  let adminToken = null;
  let setupMode = false;
  let currentMaintenanceMode = false;
  let activeTab = 'overview';

  let catalogState = {
    todayEpochDay: Math.floor(Date.now() / 86_400_000),
    household: {
      partner1Name: 'Partner 1',
      partner2Name: 'Partner 2',
      childName: 'Child',
      youngChildHelperEnabled: true
    },
    systems: [],
    tasks: [],
    toddlerChores: [],
    supplyItems: [],
    serviceLogs: []
  };

  let editingTaskSyncId = null;
  let promotingTaskMode = false;
  let editingSystemSyncId = null;
  let editingHelperSyncId = null;
  let editingSupplySyncId = null;
  let noticeTimer = null;

  const SUPPLY_CATEGORY_LABELS = {
    HOME_SYSTEM: 'Home System',
    CLEANING: 'Cleaning',
    KITCHEN: 'Kitchen',
    PET: 'Pet',
    MEDS_CARE: 'Meds & Care',
    WORKSHOP_3D: 'Workshop / 3D',
    OTHER: 'Other'
  };

  const CATEGORY_LABELS = {
    DAILY_CHORE: 'Daily Chore',
    WEEKLY_CHORE: 'Weekly Chore',
    SYSTEM_MAINTENANCE: 'System Maintenance',
    SEASONAL_AURORA: 'Seasonal (Aurora)'
  };

  const CONDITION_LABELS = {
    NEW: 'New',
    REFRESHED: 'Refreshed',
    AGING_WATCH: 'Aging — Watch'
  };

  const FLOOR_LABELS = {
    TOP_FLOOR: 'Top Floor',
    MAIN_FLOOR: 'Main Floor',
    SUB_MAIN: 'Sub-Main',
    BASEMENT: 'Basement',
    EXTERIOR_GARAGE: 'Exterior & Garage',
    WHOLE_HOME: 'Whole Home'
  };

  const els = {
    authCard: document.getElementById('authCard'),
    authTitle: document.getElementById('authTitle'),
    authDescription: document.getElementById('authDescription'),
    authForm: document.getElementById('authForm'),
    passwordInput: document.getElementById('adminPasswordInput'),
    confirmField: document.getElementById('confirmPasswordField'),
    confirmInput: document.getElementById('adminPasswordConfirmInput'),
    authSubmitBtn: document.getElementById('authSubmitBtn'),
    authError: document.getElementById('authError'),
    topbarActions: document.getElementById('topbarActions'),
    maintenancePill: document.getElementById('maintenancePill'),
    refreshBtn: document.getElementById('refreshBtn'),
    logoutBtn: document.getElementById('logoutBtn'),
    dashboardView: document.getElementById('dashboardView'),
    globalNotice: document.getElementById('globalNotice'),

    // Tabs
    tabButtons: Array.from(document.querySelectorAll('.tab-btn')),
    tempTasksTabBadge: document.getElementById('tempTasksTabBadge'),
    lowSuppliesTabBadge: document.getElementById('lowSuppliesTabBadge'),
    panels: {
      overview: document.getElementById('panelOverview'),
      tasks: document.getElementById('panelTasks'),
      systems: document.getElementById('panelSystems'),
      supplies: document.getElementById('panelSupplies'),
      helper: document.getElementById('panelHelper'),
      users: document.getElementById('panelUsers')
    },

    // Overview
    overviewTempAlert: document.getElementById('overviewTempAlert'),
    overviewTempTitle: document.getElementById('overviewTempTitle'),
    jumpToTempTasksBtn: document.getElementById('jumpToTempTasksBtn'),
    cveBanner: document.getElementById('cveBanner'),
    cveHeadline: document.getElementById('cveHeadline'),
    cveSummary: document.getElementById('cveSummary'),
    cveMetaStrip: document.getElementById('cveMetaStrip'),
    cveFindingsList: document.getElementById('cveFindingsList'),
    scanCveBtn: document.getElementById('scanCveBtn'),
    toggleMaintenanceBtn: document.getElementById('toggleMaintenanceBtn'),
    deduplicateCatalogBtn: document.getElementById('deduplicateCatalogBtn'),
    openResetCatalogModalBtn: document.getElementById('openResetCatalogModalBtn'),
    catalogMaintenanceSummary: document.getElementById('catalogMaintenanceSummary'),
    resetCatalogModal: document.getElementById('resetCatalogModal'),
    resetCatalogModalError: document.getElementById('resetCatalogModalError'),
    confirmResetCatalogBtn: document.getElementById('confirmResetCatalogBtn'),
    serverStatsLabel: document.getElementById('serverStatsLabel'),
    auditTableBody: document.getElementById('auditTableBody'),

    // Tasks Tab
    tempTasksSection: document.getElementById('tempTasksSection'),
    tempTasksCountPill: document.getElementById('tempTasksCountPill'),
    tempTasksList: document.getElementById('tempTasksList'),
    addTaskBtn: document.getElementById('addTaskBtn'),
    taskSearchInput: document.getElementById('taskSearchInput'),
    taskCategoryFilter: document.getElementById('taskCategoryFilter'),
    taskAssigneeFilter: document.getElementById('taskAssigneeFilter'),
    taskFloorFilter: document.getElementById('taskFloorFilter'),
    tasksCountLabel: document.getElementById('tasksCountLabel'),
    tasksCatalogList: document.getElementById('tasksCatalogList'),

    // Systems Tab
    addSystemBtn: document.getElementById('addSystemBtn'),
    systemsCountLabel: document.getElementById('systemsCountLabel'),
    systemsCatalogList: document.getElementById('systemsCatalogList'),

    // Supplies Tab
    addSupplyBtn: document.getElementById('addSupplyBtn'),
    suppliesCountLabel: document.getElementById('suppliesCountLabel'),
    suppliesCatalogList: document.getElementById('suppliesCatalogList'),

    // Helper Tab
    helperModeHint: document.getElementById('helperModeHint'),
    addHelperBtn: document.getElementById('addHelperBtn'),
    helperCountLabel: document.getElementById('helperCountLabel'),
    helperCatalogList: document.getElementById('helperCatalogList'),

    // Users & Settings Tab
    keyRevealCard: document.getElementById('keyRevealCard'),
    keyRevealTitle: document.getElementById('keyRevealTitle'),
    keyRevealValue: document.getElementById('keyRevealValue'),
    copyKeyBtn: document.getElementById('copyKeyBtn'),
    dismissKeyBtn: document.getElementById('dismissKeyBtn'),
    usersList: document.getElementById('usersList'),
    addUserForm: document.getElementById('addUserForm'),
    newUserName: document.getElementById('newUserName'),
    newUserRole: document.getElementById('newUserRole'),
    userActionError: document.getElementById('userActionError'),
    settingsForm: document.getElementById('settingsForm'),
    youngChildToggle: document.getElementById('youngChildToggle'),
    toddlerNameInput: document.getElementById('toddlerNameInput'),
    starGoalInput: document.getElementById('starGoalInput'),
    rewardTitleInput: document.getElementById('rewardTitleInput'),
    settingsSavedNote: document.getElementById('settingsSavedNote'),

    // Task Modal
    taskModal: document.getElementById('taskModal'),
    taskModalEyebrow: document.getElementById('taskModalEyebrow'),
    taskModalTitle: document.getElementById('taskModalTitle'),
    taskModalHint: document.getElementById('taskModalHint'),
    taskEditorForm: document.getElementById('taskEditorForm'),
    taskTitleInput: document.getElementById('taskTitleInput'),
    taskDescInput: document.getElementById('taskDescInput'),
    taskCategoryInput: document.getElementById('taskCategoryInput'),
    taskSeasonField: document.getElementById('taskSeasonField'),
    taskSeasonInput: document.getElementById('taskSeasonInput'),
    taskAssigneeInput: document.getElementById('taskAssigneeInput'),
    taskSystemInput: document.getElementById('taskSystemInput'),
    taskFloorInput: document.getElementById('taskFloorInput'),
    taskCadenceInput: document.getElementById('taskCadenceInput'),
    taskDueDateInput: document.getElementById('taskDueDateInput'),
    taskEffortInput: document.getElementById('taskEffortInput'),
    taskQuietInput: document.getElementById('taskQuietInput'),
    taskAlternatesInput: document.getElementById('taskAlternatesInput'),
    taskSurvivalInput: document.getElementById('taskSurvivalInput'),
    taskTemporaryRow: document.getElementById('taskTemporaryRow'),
    taskTemporaryInput: document.getElementById('taskTemporaryInput'),
    taskMicroStepsInput: document.getElementById('taskMicroStepsInput'),
    taskTipInput: document.getElementById('taskTipInput'),
    taskModalError: document.getElementById('taskModalError'),
    taskModalSubmitBtn: document.getElementById('taskModalSubmitBtn'),

    // System Modal
    systemModal: document.getElementById('systemModal'),
    systemModalTitle: document.getElementById('systemModalTitle'),
    systemEditorForm: document.getElementById('systemEditorForm'),
    systemNameInput: document.getElementById('systemNameInput'),
    systemCategoryInput: document.getElementById('systemCategoryInput'),
    systemConditionInput: document.getElementById('systemConditionInput'),
    systemEraInput: document.getElementById('systemEraInput'),
    systemFloorInput: document.getElementById('systemFloorInput'),
    systemIconInput: document.getElementById('systemIconInput'),
    systemModelInput: document.getElementById('systemModelInput'),
    systemSupplyInput: document.getElementById('systemSupplyInput'),
    systemSafetyInput: document.getElementById('systemSafetyInput'),
    systemModalError: document.getElementById('systemModalError'),
    systemModalSubmitBtn: document.getElementById('systemModalSubmitBtn'),

    // Helper Modal
    helperModal: document.getElementById('helperModal'),
    helperModalTitle: document.getElementById('helperModalTitle'),
    helperEditorForm: document.getElementById('helperEditorForm'),
    helperTitleInput: document.getElementById('helperTitleInput'),
    helperCheerInput: document.getElementById('helperCheerInput'),
    helperIconInput: document.getElementById('helperIconInput'),
    helperModalError: document.getElementById('helperModalError'),
    helperModalSubmitBtn: document.getElementById('helperModalSubmitBtn'),

    // Supply Modal
    supplyModal: document.getElementById('supplyModal'),
    supplyModalTitle: document.getElementById('supplyModalTitle'),
    supplyEditorForm: document.getElementById('supplyEditorForm'),
    supplyNameInput: document.getElementById('supplyNameInput'),
    supplyCategoryInput: document.getElementById('supplyCategoryInput'),
    supplySystemInput: document.getElementById('supplySystemInput'),
    supplySpecInput: document.getElementById('supplySpecInput'),
    supplyQtyInput: document.getElementById('supplyQtyInput'),
    supplyLowInput: document.getElementById('supplyLowInput'),
    supplyModalError: document.getElementById('supplyModalError'),
    supplyModalSubmitBtn: document.getElementById('supplyModalSubmitBtn'),

    // Task History & Revert Modal
    taskHistoryModal: document.getElementById('taskHistoryModal'),
    taskHistoryModalTitle: document.getElementById('taskHistoryModalTitle'),
    taskHistoryCurrentBox: document.getElementById('taskHistoryCurrentBox'),
    taskHistoryModalError: document.getElementById('taskHistoryModalError'),
    taskHistoryList: document.getElementById('taskHistoryList'),
    taskHistoryCountNote: document.getElementById('taskHistoryCountNote')
  };

  function clearChildren(node) {
    while (node.firstChild) node.removeChild(node.firstChild);
  }

  function showNotice(message, isError = false) {
    if (noticeTimer) clearTimeout(noticeTimer);
    els.globalNotice.textContent = message;
    els.globalNotice.className = isError ? 'status-banner error' : 'status-banner';
    els.globalNotice.hidden = false;
    noticeTimer = setTimeout(() => {
      els.globalNotice.hidden = true;
    }, 4500);
  }

  function formatTimestamp(ms) {
    if (!ms) return 'Never';
    try {
      return new Date(ms).toLocaleString();
    } catch {
      return String(ms);
    }
  }

  function epochDayToIsoDate(epochDay) {
    const safeDay = Number.isFinite(Number(epochDay)) ? Number(epochDay) : catalogState.todayEpochDay;
    return new Date(safeDay * 86_400_000).toISOString().slice(0, 10);
  }

  function isoDateToEpochDay(isoStr) {
    if (!isoStr || !/^\d{4}-\d{2}-\d{2}$/.test(isoStr)) {
      return catalogState.todayEpochDay;
    }
    const ms = Date.parse(`${isoStr}T00:00:00Z`);
    if (Number.isNaN(ms)) return catalogState.todayEpochDay;
    return Math.floor(ms / 86_400_000);
  }

  function formatCadence(days, isTemporary) {
    if (isTemporary) return 'One-off (Temp)';
    if (days === 1) return 'Daily';
    if (days === 7) return 'Weekly';
    if (days === 14) return 'Every 2 weeks';
    if (days === 30) return 'Monthly';
    if (days === 90) return 'Quarterly';
    if (days === 180) return 'Semi-annual';
    if (days >= 360) return 'Annual';
    return `Every ${days}d`;
  }

  function assigneeLabel(role) {
    const h = catalogState.household || {};
    if (role === 'PARTNER_1') return h.partner1Name || 'Partner 1';
    if (role === 'PARTNER_2') return h.partner2Name || 'Partner 2';
    if (role === 'CHILD') return h.childName || 'Child';
    return 'Open / Shared';
  }

  function systemNameBySyncId(syncId) {
    if (!syncId) return null;
    const match = catalogState.systems.find((s) => s.syncId === syncId);
    return match ? match.name : null;
  }

  function setActiveTab(tabName) {
    activeTab = tabName;
    for (const btn of els.tabButtons) {
      const isSelected = btn.dataset.tab === tabName;
      btn.classList.toggle('active', isSelected);
      btn.setAttribute('aria-selected', String(isSelected));
    }
    for (const [key, panel] of Object.entries(els.panels)) {
      panel.hidden = key !== tabName;
    }
  }

  function openModal(modalEl) {
    modalEl.hidden = false;
  }

  function closeModal(modalEl) {
    modalEl.hidden = true;
  }

  function makeBadge(text, extraClass = '') {
    const span = document.createElement('span');
    span.className = extraClass ? `badge ${extraClass}` : 'badge';
    span.textContent = text;
    return span;
  }

  async function apiFetch(path, options = {}) {
    const headers = { ...(options.headers || {}) };
    if (adminToken) {
      headers.Authorization = `Bearer ${adminToken}`;
    }
    if (options.body && !headers['Content-Type']) {
      headers['Content-Type'] = 'application/json';
    }
    const res = await fetch(path, { ...options, headers });
    const data = await res.json().catch(() => ({}));
    if (res.status === 401 && adminToken) {
      adminToken = null;
      showAuthView();
      throw new Error('Session expired. Please sign in again.');
    }
    if (!res.ok) {
      throw new Error(data.message || data.error || `HTTP ${res.status}`);
    }
    return data;
  }

  function showAuthView(errorMsg = '') {
    els.dashboardView.hidden = true;
    els.topbarActions.hidden = true;
    els.authCard.hidden = false;
    els.passwordInput.value = '';
    els.confirmInput.value = '';
    if (errorMsg) {
      els.authError.textContent = errorMsg;
      els.authError.hidden = false;
    } else {
      els.authError.hidden = true;
    }
  }

  function showKeyReveal(username, secretKey) {
    els.keyRevealTitle.textContent = `Secret Key for ${username}`;
    els.keyRevealValue.textContent = secretKey;
    els.keyRevealCard.hidden = false;
    els.keyRevealCard.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  function renderMaintenanceState(enabled) {
    currentMaintenanceMode = Boolean(enabled);
    if (currentMaintenanceMode) {
      els.maintenancePill.textContent = 'Maintenance Mode (503)';
      els.maintenancePill.className = 'pill danger';
      els.toggleMaintenanceBtn.textContent = 'Resume Public Sync';
      els.toggleMaintenanceBtn.className = 'btn btn-primary';
    } else {
      els.maintenancePill.textContent = 'Sync Active';
      els.maintenancePill.className = 'pill';
      els.toggleMaintenanceBtn.textContent = 'Enable Maintenance Mode';
      els.toggleMaintenanceBtn.className = 'btn btn-danger';
    }
  }

  function renderCveReport(report, nodeVersion) {
    clearChildren(els.cveMetaStrip);
    clearChildren(els.cveFindingsList);

    if (!report) {
      els.cveBanner.className = 'card cve-banner status-warn';
      els.cveHeadline.textContent = 'No CVE Scan Recorded Yet';
      els.cveSummary.textContent = 'Click "Scan CVEs Now" to check Node.js security releases and OSV advisories.';
      return;
    }

    const action = report.recommendedAction;
    if (action === 'SHUTDOWN_AND_UPDATE') {
      els.cveBanner.className = 'card cve-banner status-danger';
      els.cveHeadline.textContent = 'Shutdown & Update Recommended';
    } else if (action === 'UPDATE_SOON' || action === 'CHECK_INCOMPLETE') {
      els.cveBanner.className = 'card cve-banner status-warn';
      els.cveHeadline.textContent = action === 'UPDATE_SOON' ? 'Routine Container Update Suggested' : 'CVE Check Incomplete';
    } else {
      els.cveBanner.className = 'card cve-banner status-ok';
      els.cveHeadline.textContent = 'All Clear — No Active CVEs Found';
    }
    els.cveSummary.textContent = report.summary || '';

    const chips = [
      `Node.js: ${report.nodeVersion || nodeVersion}`,
      `Components checked: ${report.componentsCount || 0}`,
      `3rd-party npm packages: ${report.npmDependenciesCount || 0}`,
      `Last scan: ${formatTimestamp(report.checkedAtMs)}`
    ];
    for (const label of chips) {
      const span = document.createElement('span');
      span.className = 'meta-chip';
      span.textContent = label;
      els.cveMetaStrip.appendChild(span);
    }

    const findings = Array.isArray(report.findings) ? report.findings : [];
    for (const f of findings) {
      const box = document.createElement('div');
      box.className = 'finding-card';

      const title = document.createElement('strong');
      title.textContent = `[${f.severity || 'HIGH'}] ${f.id} — ${f.component} (${f.installedVersion} → ${f.fixedVersion})`;
      box.appendChild(title);

      const desc = document.createElement('p');
      desc.className = 'muted';
      desc.textContent = f.summary || '';
      box.appendChild(desc);

      els.cveFindingsList.appendChild(box);
    }
  }

  function renderUsers(users) {
    clearChildren(els.usersList);
    for (const u of users) {
      const row = document.createElement('div');
      row.className = u.isActive ? 'user-row' : 'user-row inactive';

      const left = document.createElement('div');
      left.className = 'user-meta';

      const nameLine = document.createElement('div');
      nameLine.className = 'row wrap';

      const nameInput = document.createElement('input');
      nameInput.type = 'text';
      nameInput.value = u.username;
      nameInput.maxLength = 40;
      nameInput.className = 'user-name-input';
      nameInput.setAttribute('aria-label', `Username for ${u.role}`);

      const rolePill = document.createElement('span');
      rolePill.className = u.isActive ? 'pill' : 'pill warn';
      rolePill.textContent = `${u.role.replace('_', ' ')}${u.isActive ? '' : ' (Disabled)'}`;

      nameLine.appendChild(nameInput);
      nameLine.appendChild(rolePill);

      const sub = document.createElement('span');
      sub.className = 'muted';
      sub.textContent = `Key: ${u.keyPrefix} · Last sync: ${formatTimestamp(u.lastSyncedAtMs)}`;

      left.appendChild(nameLine);
      left.appendChild(sub);

      const actions = document.createElement('div');
      actions.className = 'row wrap';

      const saveBtn = document.createElement('button');
      saveBtn.type = 'button';
      saveBtn.className = 'btn btn-secondary';
      saveBtn.textContent = 'Save Name';
      saveBtn.addEventListener('click', async () => {
        els.userActionError.hidden = true;
        try {
          await apiFetch(`/admin/api/users/${encodeURIComponent(u.id)}`, {
            method: 'PATCH',
            body: JSON.stringify({ username: nameInput.value.trim() })
          });
          await loadAll();
        } catch (err) {
          els.userActionError.textContent = err.message;
          els.userActionError.hidden = false;
        }
      });

      const rotateBtn = document.createElement('button');
      rotateBtn.type = 'button';
      rotateBtn.className = 'btn btn-primary';
      rotateBtn.textContent = 'Rotate Key';
      rotateBtn.addEventListener('click', async () => {
        els.userActionError.hidden = true;
        try {
          const result = await apiFetch(`/admin/api/users/${encodeURIComponent(u.id)}/rotate-key`, {
            method: 'POST',
            body: JSON.stringify({})
          });
          showKeyReveal(result.user.username, result.secretKey);
          await loadAll();
        } catch (err) {
          els.userActionError.textContent = err.message;
          els.userActionError.hidden = false;
        }
      });

      const toggleActiveBtn = document.createElement('button');
      toggleActiveBtn.type = 'button';
      toggleActiveBtn.className = u.isActive ? 'btn btn-ghost' : 'btn btn-secondary';
      toggleActiveBtn.textContent = u.isActive ? 'Revoke' : 'Re-Enable';
      toggleActiveBtn.addEventListener('click', async () => {
        els.userActionError.hidden = true;
        try {
          await apiFetch(`/admin/api/users/${encodeURIComponent(u.id)}`, {
            method: 'PATCH',
            body: JSON.stringify({ isActive: !u.isActive })
          });
          await loadAll();
        } catch (err) {
          els.userActionError.textContent = err.message;
          els.userActionError.hidden = false;
        }
      });

      actions.appendChild(saveBtn);
      actions.appendChild(rotateBtn);
      actions.appendChild(toggleActiveBtn);

      row.appendChild(left);
      row.appendChild(actions);
      els.usersList.appendChild(row);
    }
  }

  function renderAuditEvents(events) {
    clearChildren(els.auditTableBody);
    for (const ev of events) {
      const tr = document.createElement('tr');
      const cells = [
        formatTimestamp(ev.created_at_ms),
        ev.event_type,
        ev.actor,
        ev.ip || '—',
        ev.detail
      ];
      for (const val of cells) {
        const td = document.createElement('td');
        td.textContent = String(val);
        tr.appendChild(td);
      }
      els.auditTableBody.appendChild(tr);
    }
  }

  function refreshAssigneeDropdownLabels() {
    const h = catalogState.household || {};
    const p1 = h.partner1Name || 'Partner 1';
    const p2 = h.partner2Name || 'Partner 2';
    const ch = h.childName || 'Child';

    for (const selectEl of [els.taskAssigneeFilter, els.taskAssigneeInput]) {
      for (const opt of Array.from(selectEl.options)) {
        if (opt.value === 'PARTNER_1') opt.textContent = `${p1} (Partner 1)`;
        if (opt.value === 'PARTNER_2') opt.textContent = `${p2} (Partner 2)`;
        if (opt.value === 'CHILD') opt.textContent = `${ch} (Child)`;
      }
    }
  }

  function refreshSystemDropdownOptions() {
    for (const selectEl of [els.taskSystemInput, els.supplySystemInput]) {
      const prevVal = selectEl.value;
      clearChildren(selectEl);
      const noneOpt = document.createElement('option');
      noneOpt.value = '';
      noneOpt.textContent = 'None';
      selectEl.appendChild(noneOpt);

      for (const sys of catalogState.systems) {
        const opt = document.createElement('option');
        opt.value = sys.syncId;
        opt.textContent = `${sys.name} (${sys.category})`;
        selectEl.appendChild(opt);
      }
      selectEl.value = prevVal;
    }
  }

  function buildTaskCard(task, isQueueCard = false) {
    const item = document.createElement('div');
    item.className = task.isTemporary ? 'catalog-item temp-item' : 'catalog-item';

    const body = document.createElement('div');
    body.className = 'catalog-item-body';

    const titleEl = document.createElement('div');
    titleEl.className = 'catalog-item-title';
    titleEl.textContent = task.title;
    body.appendChild(titleEl);

    if (task.description) {
      const desc = document.createElement('p');
      desc.className = 'catalog-item-desc';
      desc.textContent = task.description;
      body.appendChild(desc);
    }

    const badges = document.createElement('div');
    badges.className = 'badge-row';

    if (task.isTemporary) {
      badges.appendChild(makeBadge('Temp (Phone Added)', 'temp'));
    }
    badges.appendChild(makeBadge(CATEGORY_LABELS[task.category] || task.category));
    if (task.season) {
      badges.appendChild(makeBadge(task.season));
    }
    if (task.houseFloor && task.houseFloor !== 'WHOLE_HOME') {
      badges.appendChild(makeBadge(FLOOR_LABELS[task.houseFloor] || task.houseFloor));
    }
    badges.appendChild(makeBadge(assigneeLabel(task.assignee), 'ok'));
    badges.appendChild(makeBadge(formatCadence(task.cadenceDays, task.isTemporary)));
    badges.appendChild(makeBadge(`Due ${epochDayToIsoDate(task.nextDueEpochDay)}`));
    badges.appendChild(makeBadge(`${task.effortPoints} pt${task.effortPoints === 1 ? '' : 's'}`));

    if (task.isQuietAfterBedtime) badges.appendChild(makeBadge('Quiet After Bedtime'));
    if (task.isSurvivalEssential) badges.appendChild(makeBadge('Survival Essential', 'ok'));
    if (task.alternatesPartners) badges.appendChild(makeBadge('Alternates'));
    const microStepsList = String(task.microSteps || '')
      .split(/\r?\n/)
      .map((s) => s.trim())
      .filter(Boolean);
    if (microStepsList.length > 0) {
      badges.appendChild(makeBadge(`${microStepsList.length} step${microStepsList.length === 1 ? '' : 's'}`));
    }

    const sysName = systemNameBySyncId(task.systemSyncId);
    if (sysName) badges.appendChild(makeBadge(`System: ${sysName}`));
    if (task.handoffFrom && task.handoffTo) {
      const noteText = task.handoffNote ? `: ${task.handoffNote}` : '';
      badges.appendChild(makeBadge(`Handoff ${assigneeLabel(task.handoffFrom)} → ${assigneeLabel(task.handoffTo)}${noteText}`, 'temp'));
    }

    body.appendChild(badges);

    if (task.auroraTip) {
      const tip = document.createElement('p');
      tip.className = 'catalog-item-tip';
      tip.textContent = `Tip: ${task.auroraTip}`;
      body.appendChild(tip);
    }

    const actions = document.createElement('div');
    actions.className = 'row wrap';

    if (task.isTemporary) {
      const promoteBtn = document.createElement('button');
      promoteBtn.type = 'button';
      promoteBtn.className = 'btn btn-amber btn-sm';
      promoteBtn.textContent = 'Make Permanent & Schedule';
      promoteBtn.addEventListener('click', () => openTaskModal(task, true));
      actions.appendChild(promoteBtn);
    }

    if (!isQueueCard) {
      const editBtn = document.createElement('button');
      editBtn.type = 'button';
      editBtn.className = 'btn btn-secondary btn-sm';
      editBtn.textContent = 'Edit';
      editBtn.addEventListener('click', () => openTaskModal(task, false));
      actions.appendChild(editBtn);
    }

    const historyBtn = document.createElement('button');
    historyBtn.type = 'button';
    historyBtn.className = 'btn btn-secondary btn-sm';
    const revCount = Number(task.revisionCount || 0);
    historyBtn.textContent = revCount > 0 ? `History (${revCount})` : 'History';
    historyBtn.addEventListener('click', () => openTaskHistoryModal(task));
    actions.appendChild(historyBtn);

    const delBtn = document.createElement('button');
    delBtn.type = 'button';
    delBtn.className = 'btn btn-danger-outline btn-sm';
    delBtn.textContent = 'Delete';
    delBtn.addEventListener('click', async () => {
      if (!window.confirm(`Remove "${task.title}"? This will sync deletion to all family phones.`)) return;
      try {
        await apiFetch(`/admin/api/tasks/${encodeURIComponent(task.syncId)}`, { method: 'DELETE' });
        showNotice(`Removed "${task.title}". Phones will update on next sync.`);
        await loadAll();
      } catch (err) {
        showNotice(err.message, true);
      }
    });
    actions.appendChild(delBtn);

    item.appendChild(body);
    item.appendChild(actions);
    return item;
  }

  function renderTasksCatalog() {
    const allTasks = catalogState.tasks || [];
    const tempTasks = allTasks.filter((t) => t.isTemporary);

    // Update badge counts
    if (tempTasks.length > 0) {
      els.tempTasksTabBadge.textContent = String(tempTasks.length);
      els.tempTasksTabBadge.hidden = false;
      els.tempTasksSection.hidden = false;
      els.tempTasksCountPill.textContent = `${tempTasks.length} Temp`;
      els.overviewTempAlert.hidden = false;
      els.overviewTempTitle.textContent =
        tempTasks.length === 1
          ? '1 phone-added temporary task is waiting for review'
          : `${tempTasks.length} phone-added temporary tasks are waiting for review`;
    } else {
      els.tempTasksTabBadge.hidden = true;
      els.tempTasksSection.hidden = true;
      els.overviewTempAlert.hidden = true;
    }

    clearChildren(els.tempTasksList);
    for (const t of tempTasks) {
      els.tempTasksList.appendChild(buildTaskCard(t, true));
    }

    const query = (els.taskSearchInput.value || '').trim().toLowerCase();
    const catFilter = els.taskCategoryFilter.value;
    const assigneeFilter = els.taskAssigneeFilter.value;
    const floorFilter = els.taskFloorFilter.value;

    const filtered = allTasks.filter((t) => {
      if (catFilter === 'TEMPORARY' && !t.isTemporary) return false;
      if (catFilter === 'QUIET' && (!t.isQuietAfterBedtime || t.houseFloor === 'TOP_FLOOR')) return false;
      if (catFilter === 'SURVIVAL' && !t.isSurvivalEssential) return false;
      if (catFilter === 'ALTERNATING' && !t.alternatesPartners) return false;
      if (
        catFilter !== 'ALL' &&
        catFilter !== 'TEMPORARY' &&
        catFilter !== 'QUIET' &&
        catFilter !== 'SURVIVAL' &&
        catFilter !== 'ALTERNATING' &&
        t.category !== catFilter
      ) {
        return false;
      }
      if (assigneeFilter !== 'ALL' && t.assignee !== assigneeFilter) return false;
      if (floorFilter !== 'ALL' && (t.houseFloor || 'WHOLE_HOME') !== floorFilter) return false;
      if (query) {
        const hay = `${t.title} ${t.description} ${t.auroraTip}`.toLowerCase();
        if (!hay.includes(query)) return false;
      }
      return true;
    });

    els.tasksCountLabel.textContent = `Showing ${filtered.length} of ${allTasks.length} synced chores & maintenance tasks`;
    clearChildren(els.tasksCatalogList);

    if (filtered.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent =
        allTasks.length === 0
          ? 'No tasks synced yet. Sync a phone once or click "+ Add Chore / Maintenance" above.'
          : 'No tasks match your current search or filter.';
      els.tasksCatalogList.appendChild(empty);
      return;
    }

    for (const task of filtered) {
      els.tasksCatalogList.appendChild(buildTaskCard(task, false));
    }
  }

  function renderSystemsCatalog() {
    const systems = catalogState.systems || [];
    const tasks = catalogState.tasks || [];
    els.systemsCountLabel.textContent = `${systems.length} home systems tracked`;
    clearChildren(els.systemsCatalogList);

    if (systems.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent = 'No home systems synced yet. Sync a phone or click "+ Add Home System".';
      els.systemsCatalogList.appendChild(empty);
      return;
    }

    for (const sys of systems) {
      const item = document.createElement('div');
      item.className = 'catalog-item';

      const body = document.createElement('div');
      body.className = 'catalog-item-body';

      const title = document.createElement('div');
      title.className = 'catalog-item-title';
      title.textContent = sys.name;
      body.appendChild(title);

      if (sys.modelOrSpec) {
        const spec = document.createElement('p');
        spec.className = 'catalog-item-desc';
        spec.textContent = sys.modelOrSpec;
        body.appendChild(spec);
      }

      const badges = document.createElement('div');
      badges.className = 'badge-row';
      const condClass = sys.condition === 'AGING_WATCH' ? 'danger' : sys.condition === 'NEW' ? 'ok' : '';
      badges.appendChild(makeBadge(CONDITION_LABELS[sys.condition] || sys.condition, condClass));
      badges.appendChild(makeBadge(sys.category));
      if (sys.houseFloor && sys.houseFloor !== 'WHOLE_HOME') {
        badges.appendChild(makeBadge(FLOOR_LABELS[sys.houseFloor] || sys.houseFloor));
      }
      if (sys.installEra) badges.appendChild(makeBadge(sys.installEra));
      const linkedCount = tasks.filter((t) => t.systemSyncId === sys.syncId).length;
      badges.appendChild(makeBadge(`${linkedCount} linked task${linkedCount === 1 ? '' : 's'}`));
      body.appendChild(badges);

      if (sys.filterOrSupplyNote) {
        const supply = document.createElement('p');
        supply.className = 'catalog-item-tip';
        supply.textContent = `Supplies: ${sys.filterOrSupplyNote}`;
        body.appendChild(supply);
      }

      if (sys.safetyOrWatchNote) {
        const safety = document.createElement('p');
        safety.className = 'catalog-item-desc';
        safety.textContent = `Watch note: ${sys.safetyOrWatchNote}`;
        body.appendChild(safety);
      }

      const sysLogs = (catalogState.serviceLogs || []).filter((l) => l.systemSyncId === sys.syncId);
      if (sysLogs.length > 0) {
        const latest = sysLogs[0];
        const logLine = document.createElement('p');
        logLine.className = 'catalog-item-tip';
        const vendorTag = latest.vendorName ? ` · ${latest.vendorName}` : ' · DIY';
        const receiptTag = latest.receiptPhotoBase64 ? ' · Receipt attached' : '';
        logLine.textContent = `Latest log (${epochDayToIsoDate(latest.performedEpochDay)}): ${latest.summary}${vendorTag}${receiptTag}`;
        body.appendChild(logLine);
      }

      const actions = document.createElement('div');
      actions.className = 'row wrap';

      const editBtn = document.createElement('button');
      editBtn.type = 'button';
      editBtn.className = 'btn btn-secondary btn-sm';
      editBtn.textContent = 'Edit';
      editBtn.addEventListener('click', () => openSystemModal(sys));

      const delBtn = document.createElement('button');
      delBtn.type = 'button';
      delBtn.className = 'btn btn-danger-outline btn-sm';
      delBtn.textContent = 'Delete';
      delBtn.addEventListener('click', async () => {
        if (!window.confirm(`Remove home system "${sys.name}"?`)) return;
        try {
          await apiFetch(`/admin/api/systems/${encodeURIComponent(sys.syncId)}`, { method: 'DELETE' });
          showNotice(`Removed home system "${sys.name}".`);
          await loadAll();
        } catch (err) {
          showNotice(err.message, true);
        }
      });

      actions.appendChild(editBtn);
      actions.appendChild(delBtn);

      item.appendChild(body);
      item.appendChild(actions);
      els.systemsCatalogList.appendChild(item);
    }
  }

  function renderSuppliesCatalog() {
    const supplies = catalogState.supplyItems || [];
    const lowCount = supplies.filter((s) => s.needsRestock).length;
    if (lowCount > 0) {
      els.lowSuppliesTabBadge.textContent = String(lowCount);
      els.lowSuppliesTabBadge.hidden = false;
    } else {
      els.lowSuppliesTabBadge.hidden = true;
    }
    els.suppliesCountLabel.textContent = `${lowCount} running low · ${supplies.length} household supplies tracked`;
    clearChildren(els.suppliesCatalogList);

    if (supplies.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent = 'No household supplies synced yet. Sync a phone or click "+ Add Supply".';
      els.suppliesCatalogList.appendChild(empty);
      return;
    }

    for (const s of supplies) {
      const item = document.createElement('div');
      item.className = s.needsRestock ? 'catalog-item temp-item' : 'catalog-item';

      const body = document.createElement('div');
      body.className = 'catalog-item-body';

      const title = document.createElement('div');
      title.className = 'catalog-item-title';
      title.textContent = s.name;
      body.appendChild(title);

      if (s.specOrSize) {
        const spec = document.createElement('p');
        spec.className = 'catalog-item-desc';
        spec.textContent = `Spec: ${s.specOrSize}`;
        body.appendChild(spec);
      }

      const badges = document.createElement('div');
      badges.className = 'badge-row';
      badges.appendChild(makeBadge(s.needsRestock ? 'Running Low' : 'Stocked', s.needsRestock ? 'temp' : 'ok'));
      badges.appendChild(makeBadge(SUPPLY_CATEGORY_LABELS[s.category] || s.category));
      const sysName = systemNameBySyncId(s.systemSyncId);
      if (sysName) badges.appendChild(makeBadge(`System: ${sysName}`));
      if (s.quantityNote) badges.appendChild(makeBadge(s.quantityNote));
      body.appendChild(badges);

      const actions = document.createElement('div');
      actions.className = 'row wrap';

      const toggleBtn = document.createElement('button');
      toggleBtn.type = 'button';
      toggleBtn.className = s.needsRestock ? 'btn btn-primary btn-sm' : 'btn btn-amber btn-sm';
      toggleBtn.textContent = s.needsRestock ? 'Mark Restocked' : 'Flag Low';
      toggleBtn.addEventListener('click', async () => {
        try {
          await apiFetch(`/admin/api/supplies/${encodeURIComponent(s.syncId)}`, {
            method: 'PUT',
            body: JSON.stringify({ needsRestock: !s.needsRestock })
          });
          showNotice(s.needsRestock ? `Marked "${s.name}" stocked.` : `Added "${s.name}" to Restock List.`);
          await loadAll();
        } catch (err) {
          showNotice(err.message, true);
        }
      });

      const editBtn = document.createElement('button');
      editBtn.type = 'button';
      editBtn.className = 'btn btn-secondary btn-sm';
      editBtn.textContent = 'Edit';
      editBtn.addEventListener('click', () => openSupplyModal(s));

      const delBtn = document.createElement('button');
      delBtn.type = 'button';
      delBtn.className = 'btn btn-danger-outline btn-sm';
      delBtn.textContent = 'Delete';
      delBtn.addEventListener('click', async () => {
        if (!window.confirm(`Remove supply "${s.name}"?`)) return;
        try {
          await apiFetch(`/admin/api/supplies/${encodeURIComponent(s.syncId)}`, { method: 'DELETE' });
          showNotice(`Removed supply "${s.name}".`);
          await loadAll();
        } catch (err) {
          showNotice(err.message, true);
        }
      });

      actions.appendChild(toggleBtn);
      actions.appendChild(editBtn);
      actions.appendChild(delBtn);

      item.appendChild(body);
      item.appendChild(actions);
      els.suppliesCatalogList.appendChild(item);
    }
  }

  function renderHelperCatalog() {
    const chores = catalogState.toddlerChores || [];
    const helperEnabled = Boolean(catalogState.household?.youngChildHelperEnabled);
    els.helperModeHint.textContent = helperEnabled
      ? 'Young Child Helper Mode is currently ENABLED. These chores appear in the Star Jar on parent phones.'
      : 'Young Child Helper Mode is currently OFF (toggle it in Users & Settings). You can still edit chores below.';

    els.helperCountLabel.textContent = `${chores.length} helper chores configured`;
    if (els.catalogMaintenanceSummary) {
      const taskCount = (catalogState.tasks || []).length;
      const sysCount = (catalogState.systems || []).length;
      const supCount = (catalogState.supplyItems || []).length;
      const epoch = catalogState.catalogEpoch || 1;
      els.catalogMaintenanceSummary.textContent = `Active master catalog: ${taskCount} tasks · ${sysCount} home systems · ${supCount} supplies · ${chores.length} helper chores (Catalog Epoch #${epoch})`;
    }
    clearChildren(els.helperCatalogList);

    if (chores.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent = 'No helper chores yet. Click "+ Add Helper Chore" to create one.';
      els.helperCatalogList.appendChild(empty);
      return;
    }

    for (const c of chores) {
      const item = document.createElement('div');
      item.className = 'catalog-item';

      const body = document.createElement('div');
      body.className = 'catalog-item-body';

      const title = document.createElement('div');
      title.className = 'catalog-item-title';
      title.textContent = c.title;
      body.appendChild(title);

      const cheer = document.createElement('p');
      cheer.className = 'catalog-item-desc';
      cheer.textContent = `Cheer: "${c.encouragement}"`;
      body.appendChild(cheer);

      const badges = document.createElement('div');
      badges.className = 'badge-row';
      badges.appendChild(makeBadge(`Icon: ${c.iconKey}`));
      badges.appendChild(makeBadge(`★ ${c.starsEarnedThisWeek} this week`, 'ok'));
      if (c.completedToday) badges.appendChild(makeBadge('Done Today'));
      body.appendChild(badges);

      const actions = document.createElement('div');
      actions.className = 'row wrap';

      const editBtn = document.createElement('button');
      editBtn.type = 'button';
      editBtn.className = 'btn btn-secondary btn-sm';
      editBtn.textContent = 'Edit';
      editBtn.addEventListener('click', () => openHelperModal(c));

      const delBtn = document.createElement('button');
      delBtn.type = 'button';
      delBtn.className = 'btn btn-danger-outline btn-sm';
      delBtn.textContent = 'Delete';
      delBtn.addEventListener('click', async () => {
        if (!window.confirm(`Remove helper chore "${c.title}"?`)) return;
        try {
          await apiFetch(`/admin/api/toddler-chores/${encodeURIComponent(c.syncId)}`, { method: 'DELETE' });
          showNotice(`Removed helper chore "${c.title}".`);
          await loadAll();
        } catch (err) {
          showNotice(err.message, true);
        }
      });

      actions.appendChild(editBtn);
      actions.appendChild(delBtn);

      item.appendChild(body);
      item.appendChild(actions);
      els.helperCatalogList.appendChild(item);
    }
  }

  function openTaskModal(task = null, promoteMode = false) {
    editingTaskSyncId = task ? task.syncId : null;
    promotingTaskMode = Boolean(promoteMode && task);
    els.taskModalError.hidden = true;
    refreshSystemDropdownOptions();

    if (promotingTaskMode) {
      els.taskModalEyebrow.textContent = 'Promote Temporary Task';
      els.taskModalTitle.textContent = 'Make Permanent & Set Schedule';
      els.taskModalHint.textContent =
        'Choose how often this task should repeat, assign a partner or system, and save to make it part of the permanent synced schedule.';
      els.taskModalHint.hidden = false;
      els.taskModalSubmitBtn.textContent = 'Promote to Permanent';
      els.taskTemporaryRow.hidden = true;
    } else if (task) {
      els.taskModalEyebrow.textContent = 'Edit Catalog Item';
      els.taskModalTitle.textContent = 'Edit Chore or Maintenance Task';
      els.taskModalHint.hidden = true;
      els.taskModalSubmitBtn.textContent = 'Save Changes';
      els.taskTemporaryRow.hidden = false;
    } else {
      els.taskModalEyebrow.textContent = 'New Catalog Item';
      els.taskModalTitle.textContent = 'Add Chore or Maintenance Task';
      els.taskModalHint.hidden = true;
      els.taskModalSubmitBtn.textContent = 'Create Task';
      els.taskTemporaryRow.hidden = false;
    }

    els.taskTitleInput.value = task ? task.title : '';
    els.taskDescInput.value = task ? task.description : '';
    els.taskCategoryInput.value = task ? task.category : 'WEEKLY_CHORE';
    els.taskSeasonInput.value = task && task.season ? task.season : 'SPRING';
    els.taskSeasonField.hidden = els.taskCategoryInput.value !== 'SEASONAL_AURORA';
    els.taskAssigneeInput.value = task ? task.assignee : 'PARTNER_1';
    els.taskSystemInput.value = task && task.systemSyncId ? task.systemSyncId : '';
    els.taskFloorInput.value = task && task.houseFloor ? task.houseFloor : 'MAIN_FLOOR';
    els.taskCadenceInput.value = String(task ? task.cadenceDays : 7);
    els.taskDueDateInput.value = epochDayToIsoDate(task ? task.nextDueEpochDay : catalogState.todayEpochDay);
    els.taskEffortInput.value = String(task ? task.effortPoints : 1);
    els.taskQuietInput.checked = Boolean(task && task.isQuietAfterBedtime);
    els.taskAlternatesInput.checked = Boolean(task && task.alternatesPartners);
    els.taskSurvivalInput.checked = Boolean(task && task.isSurvivalEssential);
    els.taskTemporaryInput.checked = promotingTaskMode ? false : Boolean(task && task.isTemporary);
    els.taskMicroStepsInput.value = task ? (task.microSteps || '') : '';
    els.taskTipInput.value = task ? task.auroraTip : '';

    openModal(els.taskModal);
    if (promotingTaskMode) {
      els.taskCadenceInput.focus();
      els.taskCadenceInput.select();
    } else {
      els.taskTitleInput.focus();
    }
  }

  function openSystemModal(sys = null) {
    editingSystemSyncId = sys ? sys.syncId : null;
    els.systemModalError.hidden = true;
    els.systemModalTitle.textContent = sys ? 'Edit Home System' : 'Add Home System';
    els.systemModalSubmitBtn.textContent = sys ? 'Save Changes' : 'Add Home System';

    els.systemNameInput.value = sys ? sys.name : '';
    els.systemCategoryInput.value = sys ? sys.category : 'Home System';
    els.systemConditionInput.value = sys ? sys.condition : 'REFRESHED';
    els.systemEraInput.value = sys ? sys.installEra : '1980s Original';
    els.systemFloorInput.value = sys && sys.houseFloor ? sys.houseFloor : 'BASEMENT';
    els.systemIconInput.value = sys ? sys.iconKey : 'appliance';
    els.systemModelInput.value = sys ? sys.modelOrSpec : '';
    els.systemSupplyInput.value = sys ? sys.filterOrSupplyNote : '';
    els.systemSafetyInput.value = sys ? sys.safetyOrWatchNote : '';

    openModal(els.systemModal);
    els.systemNameInput.focus();
  }

  function openHelperModal(chore = null) {
    editingHelperSyncId = chore ? chore.syncId : null;
    els.helperModalError.hidden = true;
    els.helperModalTitle.textContent = chore ? 'Edit Helper Chore' : 'Add Helper Chore';
    els.helperModalSubmitBtn.textContent = chore ? 'Save Changes' : 'Add Helper Chore';

    els.helperTitleInput.value = chore ? chore.title : '';
    els.helperCheerInput.value = chore ? chore.encouragement : 'Awesome helper star!';
    els.helperIconInput.value = chore ? chore.iconKey : 'toys';

    openModal(els.helperModal);
    els.helperTitleInput.focus();
  }

  function openSupplyModal(supply = null) {
    editingSupplySyncId = supply ? supply.syncId : null;
    els.supplyModalError.hidden = true;
    refreshSystemDropdownOptions();
    els.supplyModalTitle.textContent = supply ? 'Edit Household Supply' : 'Add Household Supply';
    els.supplyModalSubmitBtn.textContent = supply ? 'Save Changes' : 'Add Supply';

    els.supplyNameInput.value = supply ? supply.name : '';
    els.supplyCategoryInput.value = supply ? supply.category : 'HOME_SYSTEM';
    els.supplySystemInput.value = supply && supply.systemSyncId ? supply.systemSyncId : '';
    els.supplySpecInput.value = supply ? supply.specOrSize : '';
    els.supplyQtyInput.value = supply ? supply.quantityNote : '';
    els.supplyLowInput.checked = Boolean(supply && supply.needsRestock);

    openModal(els.supplyModal);
    els.supplyNameInput.focus();
  }

  function formatChangeSource(source) {
    if (source === 'phone_sync') return 'Phone Sync';
    if (source === 'admin_edit') return 'Admin Edit';
    if (source === 'admin_promote') return 'Admin Promote';
    if (source === 'admin_revert') return 'Admin Revert';
    if (source === 'admin_delete') return 'Admin Delete';
    return source || 'Change';
  }

  function buildSnapshotBadges(snap) {
    const badges = document.createElement('div');
    badges.className = 'badge-row';
    badges.appendChild(makeBadge(CATEGORY_LABELS[snap.category] || snap.category));
    if (snap.season) badges.appendChild(makeBadge(snap.season));
    if (snap.houseFloor && snap.houseFloor !== 'WHOLE_HOME') {
      badges.appendChild(makeBadge(FLOOR_LABELS[snap.houseFloor] || snap.houseFloor));
    }
    badges.appendChild(makeBadge(assigneeLabel(snap.assignee), 'ok'));
    badges.appendChild(makeBadge(formatCadence(snap.cadenceDays, snap.isTemporary)));
    badges.appendChild(makeBadge(`Due ${epochDayToIsoDate(snap.nextDueEpochDay)}`));
    badges.appendChild(makeBadge(`${snap.effortPoints} pt${snap.effortPoints === 1 ? '' : 's'}`));
    if (snap.isQuietAfterBedtime) badges.appendChild(makeBadge('Quiet'));
    if (snap.isSurvivalEssential) badges.appendChild(makeBadge('Survival Essential', 'ok'));
    if (snap.alternatesPartners) badges.appendChild(makeBadge('Alternates'));
    const steps = String(snap.microSteps || '')
      .split(/\r?\n/)
      .map((s) => s.trim())
      .filter(Boolean);
    if (steps.length > 0) {
      badges.appendChild(makeBadge(`${steps.length} step${steps.length === 1 ? '' : 's'}`));
    }
    const sysName = systemNameBySyncId(snap.systemSyncId);
    if (sysName) badges.appendChild(makeBadge(`System: ${sysName}`));
    return badges;
  }

  async function openTaskHistoryModal(task) {
    els.taskHistoryModalError.hidden = true;
    els.taskHistoryModalTitle.textContent = task.title;
    clearChildren(els.taskHistoryCurrentBox);
    clearChildren(els.taskHistoryList);
    els.taskHistoryCountNote.textContent = 'Loading change history...';

    const loadingEl = document.createElement('div');
    loadingEl.className = 'empty-state';
    loadingEl.textContent = 'Loading previous snapshots...';
    els.taskHistoryList.appendChild(loadingEl);
    openModal(els.taskHistoryModal);

    try {
      const data = await apiFetch(`/admin/api/tasks/${encodeURIComponent(task.syncId)}/history`);
      renderTaskHistoryContent(data.task, data.revisions || []);
    } catch (err) {
      clearChildren(els.taskHistoryList);
      els.taskHistoryCountNote.textContent = '';
      els.taskHistoryModalError.textContent = err.message;
      els.taskHistoryModalError.hidden = false;
    }
  }

  function renderTaskHistoryContent(currentTask, revisions) {
    els.taskHistoryModalTitle.textContent = currentTask.title;
    clearChildren(els.taskHistoryCurrentBox);
    clearChildren(els.taskHistoryList);

    const curLabel = document.createElement('span');
    curLabel.className = 'eyebrow';
    curLabel.textContent = 'Current Active State';
    els.taskHistoryCurrentBox.appendChild(curLabel);

    const curTitle = document.createElement('strong');
    curTitle.textContent = currentTask.title;
    els.taskHistoryCurrentBox.appendChild(curTitle);

    if (currentTask.description) {
      const curDesc = document.createElement('p');
      curDesc.className = 'catalog-item-desc';
      curDesc.textContent = currentTask.description;
      els.taskHistoryCurrentBox.appendChild(curDesc);
    }
    els.taskHistoryCurrentBox.appendChild(buildSnapshotBadges(currentTask));

    els.taskHistoryCountNote.textContent =
      revisions.length === 0
        ? 'No previous edits recorded yet'
        : `${revisions.length} saved previous state${revisions.length === 1 ? '' : 's'} (up to 25 kept)`;

    if (revisions.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent =
        'No previous revisions recorded for this task yet. Edits from phones or the Admin Console will automatically appear here.';
      els.taskHistoryList.appendChild(empty);
      return;
    }

    for (const rev of revisions) {
      const snap = rev.snapshot || {};
      const entry = document.createElement('div');
      entry.className = 'history-entry';

      const header = document.createElement('div');
      header.className = 'history-entry-header';

      const metaCol = document.createElement('div');
      metaCol.className = 'stack-sm';

      const metaBadges = document.createElement('div');
      metaBadges.className = 'badge-row';
      metaBadges.appendChild(makeBadge(`Snapshot #${rev.id}`));
      metaBadges.appendChild(
        makeBadge(
          formatChangeSource(rev.changeSource),
          rev.changeSource === 'phone_sync' ? 'temp' : rev.changeSource === 'admin_revert' ? 'ok' : ''
        )
      );
      metaBadges.appendChild(makeBadge(`by ${rev.changedBy || 'unknown'}`));
      metaBadges.appendChild(makeBadge(formatTimestamp(rev.changedAtMs)));
      metaCol.appendChild(metaBadges);

      const summaryEl = document.createElement('p');
      summaryEl.className = 'history-summary';
      summaryEl.textContent = rev.changeSummary || 'Task modified';
      metaCol.appendChild(summaryEl);

      const revertBtn = document.createElement('button');
      revertBtn.type = 'button';
      revertBtn.className = 'btn btn-amber btn-sm';
      revertBtn.textContent = 'Revert to This State';
      revertBtn.addEventListener('click', async () => {
        const snapTitle = snap.title || currentTask.title;
        if (
          !window.confirm(
            `Revert "${currentTask.title}" back to Snapshot #${rev.id} ("${snapTitle}")? The current state will also be saved in history so you can undo if needed.`
          )
        ) {
          return;
        }
        els.taskHistoryModalError.hidden = true;
        revertBtn.disabled = true;
        revertBtn.textContent = 'Reverting...';
        try {
          const result = await apiFetch(
            `/admin/api/tasks/${encodeURIComponent(currentTask.syncId)}/revert/${encodeURIComponent(String(rev.id))}`,
            { method: 'POST', body: JSON.stringify({}) }
          );
          showNotice(`Reverted "${result.task.title}" to Snapshot #${rev.id}. Phones will update on next sync.`);
          await loadAll();
          const refreshed = await apiFetch(`/admin/api/tasks/${encodeURIComponent(currentTask.syncId)}/history`);
          renderTaskHistoryContent(refreshed.task, refreshed.revisions || []);
        } catch (err) {
          els.taskHistoryModalError.textContent = err.message;
          els.taskHistoryModalError.hidden = false;
          revertBtn.disabled = false;
          revertBtn.textContent = 'Revert to This State';
        }
      });

      header.appendChild(metaCol);
      header.appendChild(revertBtn);
      entry.appendChild(header);

      const snapBox = document.createElement('div');
      snapBox.className = 'history-snapshot-box';

      const snapLabel = document.createElement('span');
      snapLabel.className = 'muted';
      snapLabel.textContent = 'State before that change:';
      snapBox.appendChild(snapLabel);

      const snapTitleEl = document.createElement('strong');
      snapTitleEl.textContent = snap.title || '(Untitled)';
      snapBox.appendChild(snapTitleEl);

      if (snap.description) {
        const snapDesc = document.createElement('p');
        snapDesc.className = 'catalog-item-desc';
        snapDesc.textContent = snap.description;
        snapBox.appendChild(snapDesc);
      }

      snapBox.appendChild(buildSnapshotBadges(snap));

      if (snap.auroraTip) {
        const tip = document.createElement('p');
        tip.className = 'catalog-item-tip';
        tip.textContent = `Tip: ${snap.auroraTip}`;
        snapBox.appendChild(tip);
      }

      entry.appendChild(snapBox);
      els.taskHistoryList.appendChild(entry);
    }
  }

  async function loadAll() {
    const [dashboard, catalog] = await Promise.all([
      apiFetch('/admin/api/dashboard'),
      apiFetch('/admin/api/catalog')
    ]);

    els.authCard.hidden = true;
    els.topbarActions.hidden = false;
    els.dashboardView.hidden = false;

    catalogState = catalog;

    renderMaintenanceState(dashboard.maintenanceMode);
    renderCveReport(dashboard.latestCveReport, dashboard.nodeVersion);
    renderUsers(dashboard.users || []);
    renderAuditEvents(dashboard.auditEvents || []);

    const h = dashboard.household || {};
    els.youngChildToggle.checked = Boolean(h.youngChildHelperEnabled);
    els.toddlerNameInput.value = h.toddlerName || 'Little Helper';
    els.starGoalInput.value = String(h.weeklyStarGoal || 10);
    els.rewardTitleInput.value = h.weeklyRewardTitle || 'Park & Ice Cream Outing';
    els.serverStatsLabel.textContent = `Revision #${dashboard.serverRevision} · Uptime ${Math.floor((dashboard.uptimeSec || 0) / 60)}m`;

    refreshAssigneeDropdownLabels();
    refreshSystemDropdownOptions();
    renderTasksCatalog();
    renderSystemsCatalog();
    renderSuppliesCatalog();
    renderHelperCatalog();
  }

  async function init() {
    try {
      const status = await apiFetch('/admin/api/status');
      setupMode = !status.configured;
      if (setupMode) {
        els.authTitle.textContent = 'First-Run Admin Password Setup';
        els.authDescription.textContent =
          'Set a strong password (min 10 characters) to protect your LAN Admin Console, or set ADMIN_PASSWORD in your Unraid Docker environment.';
        els.confirmField.hidden = false;
        els.confirmInput.required = true;
        els.authSubmitBtn.textContent = 'Create Admin Password';
      }
      showAuthView();
    } catch (err) {
      showAuthView(`Unable to reach admin server: ${err.message}`);
    }
  }

  // Tab switching
  for (const btn of els.tabButtons) {
    btn.addEventListener('click', () => setActiveTab(btn.dataset.tab));
  }
  els.jumpToTempTasksBtn.addEventListener('click', () => setActiveTab('tasks'));

  // Modal close buttons & backdrop click
  for (const closeBtn of Array.from(document.querySelectorAll('[data-close-modal]'))) {
    closeBtn.addEventListener('click', () => {
      const modal = document.getElementById(closeBtn.dataset.closeModal);
      if (modal) closeModal(modal);
    });
  }
  for (const modal of [els.taskModal, els.systemModal, els.helperModal, els.supplyModal, els.resetCatalogModal, els.taskHistoryModal]) {
    if (!modal) continue;
    modal.addEventListener('click', (e) => {
      if (e.target === modal) closeModal(modal);
    });
  }
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      closeModal(els.taskModal);
      closeModal(els.systemModal);
      closeModal(els.helperModal);
      closeModal(els.supplyModal);
      closeModal(els.resetCatalogModal);
      closeModal(els.taskHistoryModal);
    }
  });

  // Auth form
  els.authForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    els.authError.hidden = true;
    const password = els.passwordInput.value;
    if (setupMode) {
      if (password.length < 10) {
        els.authError.textContent = 'Admin password must be at least 10 characters.';
        els.authError.hidden = false;
        return;
      }
      if (password !== els.confirmInput.value) {
        els.authError.textContent = 'Passwords do not match.';
        els.authError.hidden = false;
        return;
      }
    }
    try {
      const endpoint = setupMode ? '/admin/api/setup' : '/admin/api/login';
      const result = await apiFetch(endpoint, {
        method: 'POST',
        body: JSON.stringify({ password })
      });
      adminToken = result.token;
      setupMode = false;
      els.confirmField.hidden = true;
      els.confirmInput.required = false;
      await loadAll();
    } catch (err) {
      els.authError.textContent = err.message;
      els.authError.hidden = false;
    }
  });

  els.refreshBtn.addEventListener('click', () => {
    loadAll().catch((err) => showAuthView(err.message));
  });

  els.logoutBtn.addEventListener('click', async () => {
    try {
      await apiFetch('/admin/api/logout', { method: 'POST', body: JSON.stringify({}) });
    } catch {
      // ignore
    }
    adminToken = null;
    els.keyRevealCard.hidden = true;
    showAuthView();
  });

  els.scanCveBtn.addEventListener('click', async () => {
    els.scanCveBtn.disabled = true;
    els.scanCveBtn.textContent = 'Scanning...';
    try {
      await apiFetch('/admin/api/cve/scan', { method: 'POST', body: JSON.stringify({}) });
      await loadAll();
    } finally {
      els.scanCveBtn.disabled = false;
      els.scanCveBtn.textContent = 'Scan CVEs Now';
    }
  });

  els.toggleMaintenanceBtn.addEventListener('click', async () => {
    await apiFetch('/admin/api/maintenance', {
      method: 'POST',
      body: JSON.stringify({ enabled: !currentMaintenanceMode })
    });
    await loadAll();
  });

  els.copyKeyBtn.addEventListener('click', async () => {
    const val = els.keyRevealValue.textContent || '';
    if (navigator.clipboard && val) {
      await navigator.clipboard.writeText(val);
      els.copyKeyBtn.textContent = 'Copied!';
      setTimeout(() => {
        els.copyKeyBtn.textContent = 'Copy Key';
      }, 1800);
    }
  });

  els.dismissKeyBtn.addEventListener('click', () => {
    els.keyRevealValue.textContent = '';
    els.keyRevealCard.hidden = true;
  });

  // Catalog filter controls
  els.taskSearchInput.addEventListener('input', renderTasksCatalog);
  els.taskCategoryFilter.addEventListener('change', renderTasksCatalog);
  els.taskAssigneeFilter.addEventListener('change', renderTasksCatalog);
  els.taskFloorFilter.addEventListener('change', renderTasksCatalog);
  els.taskCategoryInput.addEventListener('change', () => {
    els.taskSeasonField.hidden = els.taskCategoryInput.value !== 'SEASONAL_AURORA';
  });

  // Open creation modals
  els.addTaskBtn.addEventListener('click', () => openTaskModal(null, false));
  els.addSystemBtn.addEventListener('click', () => openSystemModal(null));
  els.addSupplyBtn.addEventListener('click', () => openSupplyModal(null));
  els.addHelperBtn.addEventListener('click', () => openHelperModal(null));

  // Save Task (Create / Update / Promote)
  els.taskEditorForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    els.taskModalError.hidden = true;
    const payload = {
      title: els.taskTitleInput.value.trim(),
      description: els.taskDescInput.value.trim(),
      category: els.taskCategoryInput.value,
      season: els.taskCategoryInput.value === 'SEASONAL_AURORA' ? els.taskSeasonInput.value : null,
      systemSyncId: els.taskSystemInput.value || null,
      assignee: els.taskAssigneeInput.value,
      effortPoints: Number(els.taskEffortInput.value),
      cadenceDays: Number(els.taskCadenceInput.value),
      nextDueEpochDay: isoDateToEpochDay(els.taskDueDateInput.value),
      isQuietAfterBedtime: els.taskQuietInput.checked,
      alternatesPartners: els.taskAlternatesInput.checked,
      isSurvivalEssential: els.taskSurvivalInput.checked,
      isTemporary: promotingTaskMode ? false : els.taskTemporaryInput.checked,
      houseFloor: els.taskFloorInput.value,
      microSteps: els.taskMicroStepsInput.value.trim(),
      auroraTip: els.taskTipInput.value.trim()
    };

    try {
      if (promotingTaskMode && editingTaskSyncId) {
        await apiFetch(`/admin/api/tasks/${encodeURIComponent(editingTaskSyncId)}/promote`, {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        showNotice(`Promoted "${payload.title}" to permanent schedule (every ${payload.cadenceDays}d).`);
      } else if (editingTaskSyncId) {
        await apiFetch(`/admin/api/tasks/${encodeURIComponent(editingTaskSyncId)}`, {
          method: 'PUT',
          body: JSON.stringify(payload)
        });
        showNotice(`Updated "${payload.title}".`);
      } else {
        await apiFetch('/admin/api/tasks', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        showNotice(`Added "${payload.title}" to synced catalog.`);
      }
      closeModal(els.taskModal);
      await loadAll();
    } catch (err) {
      els.taskModalError.textContent = err.message;
      els.taskModalError.hidden = false;
    }
  });

  // Save Home System
  els.systemEditorForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    els.systemModalError.hidden = true;
    const payload = {
      name: els.systemNameInput.value.trim(),
      category: els.systemCategoryInput.value.trim(),
      condition: els.systemConditionInput.value,
      installEra: els.systemEraInput.value.trim(),
      houseFloor: els.systemFloorInput.value,
      iconKey: els.systemIconInput.value,
      modelOrSpec: els.systemModelInput.value.trim(),
      filterOrSupplyNote: els.systemSupplyInput.value.trim(),
      safetyOrWatchNote: els.systemSafetyInput.value.trim()
    };

    try {
      if (editingSystemSyncId) {
        await apiFetch(`/admin/api/systems/${encodeURIComponent(editingSystemSyncId)}`, {
          method: 'PUT',
          body: JSON.stringify(payload)
        });
        showNotice(`Updated home system "${payload.name}".`);
      } else {
        await apiFetch('/admin/api/systems', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        showNotice(`Added home system "${payload.name}".`);
      }
      closeModal(els.systemModal);
      await loadAll();
    } catch (err) {
      els.systemModalError.textContent = err.message;
      els.systemModalError.hidden = false;
    }
  });

  // Save Helper Chore
  els.helperEditorForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    els.helperModalError.hidden = true;
    const payload = {
      title: els.helperTitleInput.value.trim(),
      encouragement: els.helperCheerInput.value.trim(),
      iconKey: els.helperIconInput.value
    };

    try {
      if (editingHelperSyncId) {
        await apiFetch(`/admin/api/toddler-chores/${encodeURIComponent(editingHelperSyncId)}`, {
          method: 'PUT',
          body: JSON.stringify(payload)
        });
        showNotice(`Updated helper chore "${payload.title}".`);
      } else {
        await apiFetch('/admin/api/toddler-chores', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        showNotice(`Added helper chore "${payload.title}".`);
      }
      closeModal(els.helperModal);
      await loadAll();
    } catch (err) {
      els.helperModalError.textContent = err.message;
      els.helperModalError.hidden = false;
    }
  });

  // Save Supply Item
  els.supplyEditorForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    els.supplyModalError.hidden = true;
    const payload = {
      name: els.supplyNameInput.value.trim(),
      category: els.supplyCategoryInput.value,
      systemSyncId: els.supplySystemInput.value || null,
      specOrSize: els.supplySpecInput.value.trim(),
      quantityNote: els.supplyQtyInput.value.trim(),
      needsRestock: els.supplyLowInput.checked
    };

    try {
      if (editingSupplySyncId) {
        await apiFetch(`/admin/api/supplies/${encodeURIComponent(editingSupplySyncId)}`, {
          method: 'PUT',
          body: JSON.stringify(payload)
        });
        showNotice(`Updated supply "${payload.name}".`);
      } else {
        await apiFetch('/admin/api/supplies', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        showNotice(`Added supply "${payload.name}".`);
      }
      closeModal(els.supplyModal);
      await loadAll();
    } catch (err) {
      els.supplyModalError.textContent = err.message;
      els.supplyModalError.hidden = false;
    }
  });

  // Users & Settings forms
  els.addUserForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    els.userActionError.hidden = true;
    try {
      const created = await apiFetch('/admin/api/users', {
        method: 'POST',
        body: JSON.stringify({
          username: els.newUserName.value.trim(),
          role: els.newUserRole.value
        })
      });
      els.newUserName.value = '';
      showKeyReveal(created.user.username, created.secretKey);
      await loadAll();
    } catch (err) {
      els.userActionError.textContent = err.message;
      els.userActionError.hidden = false;
    }
  });

  els.settingsForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    els.settingsSavedNote.textContent = 'Saving...';
    try {
      await apiFetch('/admin/api/settings', {
        method: 'PUT',
        body: JSON.stringify({
          youngChildHelperEnabled: els.youngChildToggle.checked,
          toddlerName: els.toddlerNameInput.value.trim(),
          weeklyStarGoal: Number(els.starGoalInput.value),
          weeklyRewardTitle: els.rewardTitleInput.value.trim()
        })
      });
      els.settingsSavedNote.textContent = 'Saved! Phones will receive this on next sync.';
      await loadAll();
    } catch (err) {
      els.settingsSavedNote.textContent = err.message;
    }
  });

  // Catalog Maintenance: Deduplicate Existing Data
  if (els.deduplicateCatalogBtn) {
    els.deduplicateCatalogBtn.addEventListener('click', async () => {
      els.deduplicateCatalogBtn.disabled = true;
      els.deduplicateCatalogBtn.textContent = 'Deduplicating...';
      try {
        const res = await apiFetch('/admin/api/catalog/deduplicate', { method: 'POST', body: JSON.stringify({}) });
        const r = res.removed || {};
        if (r.total > 0) {
          showNotice(
            `Deduplicated catalog: removed ${r.tasks || 0} task(s), ${r.systems || 0} system(s), ${r.supplyItems || 0} supply(s), ${r.toddlerChores || 0} helper chore(s), and ${r.serviceLogs || 0} duplicate log(s). Phones will clean up automatically on next sync.`
          );
        } else {
          showNotice('No duplicate tasks, systems, supplies, or helper chores were found.');
        }
        await loadAll();
      } catch (err) {
        showNotice(err.message, true);
      } finally {
        els.deduplicateCatalogBtn.disabled = false;
        els.deduplicateCatalogBtn.textContent = 'Deduplicate Existing Data';
      }
    });
  }

  // Catalog Maintenance: Full Catalog Reset Modal & Confirm
  if (els.openResetCatalogModalBtn) {
    els.openResetCatalogModalBtn.addEventListener('click', () => {
      els.resetCatalogModalError.hidden = true;
      openModal(els.resetCatalogModal);
    });
  }

  if (els.confirmResetCatalogBtn) {
    els.confirmResetCatalogBtn.addEventListener('click', async () => {
      els.resetCatalogModalError.hidden = true;
      els.confirmResetCatalogBtn.disabled = true;
      els.confirmResetCatalogBtn.textContent = 'Resetting...';
      try {
        const res = await apiFetch('/admin/api/catalog/reset', { method: 'POST', body: JSON.stringify({}) });
        closeModal(els.resetCatalogModal);
        const s = res.seeded || {};
        showNotice(
          `Catalog reset to clean master list (Epoch #${res.catalogEpoch}: ${s.tasks || 0} tasks, ${s.systems || 0} systems, ${s.supplyItems || 0} supplies). Linked phones will sync the clean list automatically.`
        );
        await loadAll();
      } catch (err) {
        els.resetCatalogModalError.textContent = err.message;
        els.resetCatalogModalError.hidden = false;
      } finally {
        els.confirmResetCatalogBtn.disabled = false;
        els.confirmResetCatalogBtn.textContent = 'Yes, Reset Catalog';
      }
    });
  }

  init();
})();
