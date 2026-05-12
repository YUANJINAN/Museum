function setFormStatus(form, message, type) {
    if (!form) return;
    const statusEl = form.querySelector('.form-status');
    if (!statusEl) return;
    statusEl.textContent = message || '';
    statusEl.classList.remove('error', 'success');
    if (type) statusEl.classList.add(type);
}

let loginToastTimer = null;
let detailCardFlashTimer = null;
const pendingUserPanelStorageKey = 'museum_user_panel_action';

function ensureUserAuthModal() {
    if (document.getElementById('user-auth-modal')) {
        return;
    }
    const wrapper = document.createElement('div');
    wrapper.innerHTML = `
        <div class="modal user-auth-modal" id="user-auth-modal">
            <div class="modal-content user-auth-modal-content">
                <div class="modal-header">
                    <div class="modal-title">用户账户面板</div>
                    <button type="button" class="modal-close" aria-label="关闭">&times;</button>
                </div>
                <div class="modal-body user-auth-modal-body">
                    <div class="user-tabs">
                        <div class="tab-buttons">
                            <button class="tab-btn active" data-tab="register"><i>&#x1F4DD;</i> 用户注册</button>
                            <button class="tab-btn" data-tab="login"><i>&#x1F511;</i> 用户登录</button>
                            <button class="tab-btn" data-tab="logout"><i>&#x1F6AA;</i> 用户注销</button>
                            <button class="tab-btn" data-tab="edit"><i>&#x270F;&#xFE0F;</i> 信息修改</button>
                            <button type="button" class="tab-btn user-info-tab-btn" id="global-show-detail" hidden><i>&#x1F50D;</i> 查看用户信息</button>
                        </div>
                        <section class="user-detail-card user-panel" id="user-detail-card" hidden>
                            <div class="user-panel-title">用户信息</div>
                            <div class="user-hero">
                                <div class="user-hero-avatar" id="user-hero-avatar">U</div>
                                <div class="user-hero-main">
                                    <div class="user-hero-name" id="user-hero-name">-</div>
                                    <div class="user-hero-sub" id="user-hero-sub">-</div>
                                    <div class="user-hero-badges">
                                        <span class="user-badge user-badge-online" id="user-hero-state">未登录</span>
                                        <span class="user-badge" id="user-detail-completeness">资料完整度 0%</span>
                                    </div>
                                </div>
                            </div>
                            <div class="user-detail-list">
                                <div class="form-group user-detail-item"><label>当前用户</label><div class="detail-field" id="user-detail-current">-</div></div>
                                <div class="form-group user-detail-item"><label>主联系方式</label><div class="detail-field" id="user-detail-contact">-</div></div>
                                <div class="form-group user-detail-item"><label>用户 ID</label><div class="detail-field" id="user-detail-id">-</div></div>
                                <div class="form-group user-detail-item"><label>用户名</label><div class="detail-field" id="user-detail-username">-</div></div>
                                <div class="form-group user-detail-item"><label>显示名</label><div class="detail-field" id="user-detail-display-name">-</div></div>
                                <div class="form-group user-detail-item"><label>电子邮箱</label><div class="detail-field" id="user-detail-email">-</div></div>
                                <div class="form-group user-detail-item"><label>手机号</label><div class="detail-field" id="user-detail-phone">-</div></div>
                                <div class="form-group user-detail-item"><label>注册时间</label><div class="detail-field" id="user-detail-created-at">-</div></div>
                                <div class="form-group user-detail-item"><label>上次登录</label><div class="detail-field" id="user-detail-last-login">-</div></div>
                            </div>
                            <div class="form-status"></div>
                            <div class="form-actions user-detail-actions">
                                <button type="button" class="btn btn-secondary" id="quick-logout-btn"><i>&#x1F6AA;</i> 退出登录</button>
                            </div>
                        </section>
                        <div class="tab-content active" id="register">
                            <form class="user-form" id="register-form">
                                <div class="form-group"><label for="reg-username">用户名</label><input type="text" id="reg-username" placeholder="请输入用户名" autocomplete="username"></div>
                                <div class="form-group"><label for="reg-password">密码</label><div class="input-group"><input type="password" id="reg-password" placeholder="请输入密码" autocomplete="new-password"><button type="button" class="input-toggle" data-toggle-password="reg-password">显示</button></div></div>
                                <div class="form-group"><label for="reg-confirm">确认密码</label><div class="input-group"><input type="password" id="reg-confirm" placeholder="请再次输入密码" autocomplete="new-password"><button type="button" class="input-toggle" data-toggle-password="reg-confirm">显示</button></div></div>
                                <div class="form-group"><label for="reg-email">电子邮箱</label><input type="email" id="reg-email" placeholder="请输入电子邮箱" autocomplete="email"></div>
                                <div class="form-group"><label for="reg-phone">手机号码</label><input type="tel" id="reg-phone" placeholder="请输入手机号" autocomplete="tel"></div>
                                <div class="form-status" data-role="status"></div>
                                <div class="form-actions"><button type="reset" class="btn btn-secondary"><i>&#x1F504;</i> 重置</button><button type="submit" class="btn btn-primary"><i>&#x2705;</i> 注册</button></div>
                            </form>
                        </div>
                        <div class="tab-content" id="login">
                            <form class="user-form" id="login-form">
                                <div class="form-group"><label for="login-username">账号/手机/邮箱</label><input type="text" id="login-username" placeholder="请输入账号、手机号或邮箱" autocomplete="username"></div>
                                <div class="form-group"><label for="login-password">密码</label><div class="input-group"><input type="password" id="login-password" placeholder="请输入密码" autocomplete="current-password"><button type="button" class="input-toggle" data-toggle-password="login-password">显示</button></div></div>
                                <div class="form-note">登录后将保持会话 7 天</div>
                                <div class="form-status" data-role="status"></div>
                                <div class="form-actions"><button type="reset" class="btn btn-secondary"><i>&#x1F504;</i> 重置</button><button type="submit" class="btn btn-primary"><i>&#x1F513;</i> 登录</button></div>
                            </form>
                        </div>
                        <div class="tab-content" id="logout">
                            <div class="user-form">
                                <div class="logout-info" id="logout-info"></div>
                                <p>您确定要注销当前账号吗？账号删除后无法恢复。</p>
                                <div class="form-status" data-role="status"></div>
                                <div class="form-actions">
                                    <button class="btn btn-secondary" type="button" id="logout-show-detail"><i>&#x1F50D;</i> 查看用户信息</button>
                                    <button class="btn btn-secondary" type="button" id="logout-cancel"><i>&#x274C;</i> 取消</button>
                                    <button class="btn btn-primary" type="button" id="logout-confirm"><i>&#x1F5D1;&#xFE0F;</i> 确认注销账号</button>
                                </div>
                            </div>
                        </div>
                        <div class="tab-content" id="edit">
                            <form class="user-form" id="edit-form">
                                <div class="form-group"><label for="edit-username">用户名</label><input type="text" id="edit-username" placeholder="请输入新用户名" value=""></div>
                                <div class="form-group"><label for="edit-password">修改密码</label><div class="input-group"><input type="password" id="edit-password" placeholder="请输入新密码" autocomplete="new-password"><button type="button" class="input-toggle" data-toggle-password="edit-password">显示</button></div></div>
                                <div class="form-group"><label for="edit-confirm">确认密码</label><div class="input-group"><input type="password" id="edit-confirm" placeholder="请再次输入新密码" autocomplete="new-password"><button type="button" class="input-toggle" data-toggle-password="edit-confirm">显示</button></div></div>
                                <div class="form-group"><label for="edit-email">电子邮箱</label><input type="email" id="edit-email" placeholder="请输入新电子邮箱" value=""></div>
                                <div class="form-group"><label for="edit-phone">手机号码</label><input type="tel" id="edit-phone" placeholder="请输入新手机号" value=""></div>
                                <div class="form-status" data-role="status"></div>
                                <div class="form-actions">
                                    <button type="button" class="btn btn-secondary" id="edit-show-detail"><i>&#x1F50D;</i> 查看用户信息</button>
                                    <button type="reset" class="btn btn-secondary"><i>&#x1F504;</i> 重置</button>
                                    <button type="submit" class="btn btn-primary"><i>&#x1F4BE;</i> 保存修改</button>
                                </div>
                            </form>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    `;
    document.body.appendChild(wrapper.firstElementChild);
}

function getUserPanelRoot() {
    return document.getElementById('user-auth-modal') || document;
}

function getDisplayName(user) {
    if (!user) return '\u7528\u6237';
    return user.displayName || user.username || '\u7528\u6237';
}

function isAdminUser(user) {
    if (!user) return false;
    return String(user.role || '').toUpperCase() === 'ADMIN';
}

function formatLoginTime(value) {
    if (!value) return '';
    const date = new Date(Number(value));
    if (Number.isNaN(date.getTime())) return '';
    return date.toLocaleString();
}

function formatUserCreatedAt(value) {
    if (!value) return '\u672A\u8BBE\u7F6E';
    const normalized = typeof value === 'string' ? value.replace(' ', 'T') : value;
    const date = new Date(normalized);
    if (Number.isNaN(date.getTime())) return String(value);
    return date.toLocaleString();
}

function setDetailField(id, value, emptyFallback) {
    const el = document.getElementById(id);
    if (!el) return;
    const fallback = emptyFallback || '\u672A\u8BBE\u7F6E';
    const empty = value === null || value === undefined || value === '';
    el.textContent = empty ? fallback : String(value);
    el.classList.toggle('empty', empty || el.textContent === '-');
}

function calcProfileCompleteness(user) {
    if (!user) return 0;
    const checks = [
        !!user.username,
        !!user.displayName,
        !!user.email,
        !!user.phone
    ];
    const pass = checks.filter(Boolean).length;
    return Math.round((pass / checks.length) * 100);
}

function flashUserDetailCard() {
    const card = document.getElementById('user-detail-card');
    if (!card || card.hidden) return;
    card.classList.remove('card-updated');
    void card.offsetWidth;
    card.classList.add('card-updated');
    if (detailCardFlashTimer) clearTimeout(detailCardFlashTimer);
    detailCardFlashTimer = setTimeout(function () {
        card.classList.remove('card-updated');
    }, 900);
}

function isUserDetailOpen() {
    const card = document.getElementById('user-detail-card');
    return !!card && card.dataset.open === 'true';
}

function getActiveUserTab() {
    const root = getUserPanelRoot();
    const activeBtn = root.querySelector('.tab-btn[data-tab].active');
    return activeBtn ? activeBtn.getAttribute('data-tab') : '';
}

function hideUserDetailPanel(restoreTab) {
    const card = document.getElementById('user-detail-card');
    if (!card) return;
    const returnTab = card.dataset.returnTab || '';
    card.dataset.open = 'false';
    card.dataset.returnTab = '';
    card.hidden = true;
    setDetailButtonsActive(false);
    if (restoreTab && returnTab) {
        switchUserTab(returnTab);
    }
}

function getUserAuthModal() {
    return document.getElementById('user-auth-modal');
}

function openUserAuthModal() {
    const modal = getUserAuthModal();
    if (!modal) return;
    modal.classList.add('active');
}

function closeUserAuthModal() {
    const modal = getUserAuthModal();
    if (!modal) return;
    modal.classList.remove('active');
}

function renderUserDetailCard(highlight, forceVisible) {
    const card = document.getElementById('user-detail-card');
    if (!card) return;
    const heroName = document.getElementById('user-hero-name');
    const heroSub = document.getElementById('user-hero-sub');
    const heroAvatar = document.getElementById('user-hero-avatar');
    const heroState = document.getElementById('user-hero-state');
    const completeness = document.getElementById('user-detail-completeness');
    if (!appState.user) {
        if (heroName) heroName.textContent = '-';
        if (heroSub) heroSub.textContent = '-';
        if (heroAvatar) heroAvatar.textContent = 'U';
        if (heroState) heroState.textContent = '\u672A\u767B\u5F55';
        if (completeness) completeness.textContent = '\u8D44\u6599\u5B8C\u6574\u5EA6 0%';
        setDetailField('user-detail-current', '', '-');
        setDetailField('user-detail-contact', '', '-');
        setDetailField('user-detail-id', '', '-');
        setDetailField('user-detail-username', '', '-');
        setDetailField('user-detail-display-name', '', '-');
        setDetailField('user-detail-email', '', '-');
        setDetailField('user-detail-phone', '', '-');
        setDetailField('user-detail-created-at', '', '-');
        setDetailField('user-detail-last-login', '', '-');
        card.dataset.open = 'false';
        card.hidden = true;
        return;
    }
    const displayName = getDisplayName(appState.user);
    const profilePercent = calcProfileCompleteness(appState.user);
    const lastLoginAt = sessionStorage.getItem('museum_last_login_at');
    const loginText = formatLoginTime(lastLoginAt);
    if (heroName) heroName.textContent = displayName;
    if (heroSub) heroSub.textContent = `\u8D26\u53F7\uFF1A${appState.user.username || '-'}`;
    if (heroAvatar) heroAvatar.textContent = displayName.slice(0, 1).toUpperCase();
    if (heroState) heroState.textContent = '\u5DF2\u767B\u5F55';
    if (completeness) completeness.textContent = `\u8D44\u6599\u5B8C\u6574\u5EA6 ${profilePercent}%`;
    setFormStatus(card, '');
    setDetailField('user-detail-current', displayName);
    setDetailField('user-detail-contact', appState.user.phone || appState.user.email);
    setDetailField('user-detail-id', appState.user.id);
    setDetailField('user-detail-username', appState.user.username);
    setDetailField('user-detail-display-name', appState.user.displayName || appState.user.username);
    setDetailField('user-detail-email', appState.user.email);
    setDetailField('user-detail-phone', appState.user.phone);
    setDetailField('user-detail-created-at', formatUserCreatedAt(appState.user.createdAt));
    setDetailField('user-detail-last-login', loginText || '\u672C\u6B21\u4F1A\u8BDD');
    const shouldShow = !!forceVisible || isUserDetailOpen();
    card.hidden = !shouldShow;
    if (shouldShow && highlight) {
        flashUserDetailCard();
    }
}

function syncUserShortcuts() {
    const btn = document.getElementById('global-show-detail');
    if (!btn) return;
    btn.hidden = !appState.user;
    if (btn.hidden) {
        btn.classList.remove('active');
    }
}


function setDetailButtonsActive(active) {
    const ids = ['global-show-detail', 'logout-show-detail', 'edit-show-detail'];
    ids.forEach(function (id) {
        const el = document.getElementById(id);
        if (!el) return;
        el.classList.toggle('active', !!active);
    });
}
function refreshUserPanels(options) {
    const opts = options || {};
    updateLogoutInfo();
    markStatusOnline(!!opts.pulseStatus);
    renderUserDetailCard(!!opts.highlightDetail, !!opts.showDetail);
    syncUserShortcuts();
    syncAuthTabs(opts.preferredTab || (appState.user ? 'edit' : 'login'));
}

async function performLogout(statusContainer) {
    if (!appState.token) {
        if (statusContainer) setFormStatus(statusContainer, '\u5f53\u524d\u672a\u767b\u5f55', 'error');
        return false;
    }
    try {
        await apiRequest('/auth/logout', { method: 'POST' });
    } catch (e) {
        // ignore
    }
    setToken('');
    setUser(null);
    sessionStorage.removeItem('museum_last_login_at');
    refreshUserPanels({ preferredTab: 'login' });
    if (statusContainer) setFormStatus(statusContainer, '\u5df2\u9000\u51fa\u767b\u5f55', 'success');
    return true;
}

async function performAccountDelete(statusContainer) {
    if (!appState.token) {
        if (statusContainer) setFormStatus(statusContainer, '\u5f53\u524d\u672a\u767b\u5f55', 'error');
        return false;
    }
    try {
        await apiRequest('/auth/account', { method: 'DELETE' });
    } catch (e) {
        if (statusContainer) setFormStatus(statusContainer, e.message, 'error');
        return false;
    }
    setToken('');
    setUser(null);
    sessionStorage.removeItem('museum_last_login_at');
    refreshUserPanels({ preferredTab: 'login' });
    if (statusContainer) setFormStatus(statusContainer, '\u8d26\u53f7\u5df2\u6ce8\u9500', 'success');
    return true;
}

function showUserDetailPanel(statusContainer) {
    const detailCard = document.getElementById('user-detail-card');
    if (!appState.user || !detailCard || detailCard.hidden) {
        if (!appState.user) {
            if (statusContainer) setFormStatus(statusContainer, '\u8bf7\u5148\u767b\u5f55\u540e\u67e5\u770b\u7528\u6237\u4fe1\u606f', 'error');
            return;
        }
    }
    const root = getUserPanelRoot();
    detailCard.dataset.returnTab = getActiveUserTab() || 'edit';
    root.querySelectorAll('.tab-btn[data-tab]').forEach(function (button) {
        button.classList.remove('active');
    });
    root.querySelectorAll('.tab-content').forEach(function (content) {
        content.classList.remove('active');
    });
    detailCard.dataset.open = 'true';
    renderUserDetailCard(true, true);
    setDetailButtonsActive(true);
    detailCard.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

function openUserPanel(action) {
    const requested = action || 'open';
    let resolved = requested === 'open'
        ? (appState.user ? 'profile' : 'login')
        : requested;

    if (appState.user && (resolved === 'login' || resolved === 'register')) {
        resolved = 'edit';
    }

    openUserAuthModal();

    if (resolved === 'register') {
        setDetailButtonsActive(false);
        syncAuthTabs('register');
        switchUserTab('register');
        return;
    }

    if (resolved === 'profile') {
        if (!appState.user) {
            setDetailButtonsActive(false);
            syncAuthTabs('login');
            switchUserTab('login');
            return;
        }
        refreshUserPanels({
            preferredTab: 'edit'
        });
        switchUserTab('edit');
        setTimeout(function () {
            showUserDetailPanel(getUserAuthModal());
        }, 60);
        return;
    }

    if (resolved === 'edit' && appState.user) {
        setDetailButtonsActive(false);
        syncAuthTabs('edit');
        switchUserTab('edit');
        return;
    }

    setDetailButtonsActive(false);
    syncAuthTabs('login');
    switchUserTab('login');
}

window.__museumOpenUserPanel = openUserPanel;

function markStatusOnline(animated) {
    const statusEl = document.getElementById('user-status');
    if (!statusEl) return;
    statusEl.classList.toggle('online', !!appState.user);
    if (animated && appState.user) {
        statusEl.classList.remove('status-pulse');
        void statusEl.offsetWidth;
        statusEl.classList.add('status-pulse');
    } else {
        statusEl.classList.remove('status-pulse');
    }
}

function showLoginToast(message) {
    const toast = document.getElementById('login-toast');
    if (!toast) return;
    toast.textContent = message;
    toast.classList.add('show');
    if (loginToastTimer) {
        clearTimeout(loginToastTimer);
    }
    loginToastTimer = setTimeout(function () {
        toast.classList.remove('show');
    }, 2600);
}

function renderSuccessBanner(animated) {
    const banner = document.getElementById('login-success-banner');
    if (!banner) return;
    banner.hidden = false;
    banner.classList.remove('show', 'flash');
    banner.hidden = true;
}

function setSubmitting(form, submitting) {
    if (!form) return;
    const submitBtn = form.querySelector('button[type="submit"]');
    if (!submitBtn) return;
    if (submitting) {
        submitBtn.disabled = true;
        if (!submitBtn.dataset.originalText) {
            submitBtn.dataset.originalText = submitBtn.innerHTML;
        }
        submitBtn.innerHTML = '\u5904\u7406\u4e2d...';
    } else {
        submitBtn.disabled = false;
        if (submitBtn.dataset.originalText) {
            submitBtn.innerHTML = submitBtn.dataset.originalText;
            delete submitBtn.dataset.originalText;
        }
    }
}

function switchUserTab(tabId) {
    const root = getUserPanelRoot();
    const btn = root.querySelector('.tab-btn[data-tab="' + tabId + '"]');
    const panel = document.getElementById(tabId);
    if (!btn || !panel || btn.hidden || panel.hidden) return;
    hideUserDetailPanel();
    root.querySelectorAll('.tab-btn[data-tab]').forEach(function (button) {
        button.classList.remove('active');
    });
    root.querySelectorAll('.tab-content').forEach(function (content) {
        content.classList.remove('active');
    });
    btn.classList.add('active');
    panel.classList.add('active');
}

function setTabVisibility(tabId, visible) {
    const root = getUserPanelRoot();
    const btn = root.querySelector(`.tab-btn[data-tab="${tabId}"]`);
    const panel = document.getElementById(tabId);
    if (btn) btn.hidden = !visible;
    if (panel) panel.hidden = !visible;
}

function syncAuthTabs(preferredTab) {
    const loggedIn = !!appState.user;
    setTabVisibility('register', !loggedIn);
    setTabVisibility('login', !loggedIn);
    setTabVisibility('edit', loggedIn);
    setTabVisibility('logout', loggedIn);

    const root = getUserPanelRoot();
    const activeBtn = root.querySelector('.tab-btn.active');
    const activeTab = activeBtn ? activeBtn.getAttribute('data-tab') : '';
    const activeHidden = !activeBtn || activeBtn.hidden;
    if (activeHidden) {
        switchUserTab(preferredTab || (loggedIn ? 'edit' : 'login'));
        return;
    }
    if (preferredTab && activeTab !== preferredTab) {
        switchUserTab(preferredTab);
    }
}

function updateLogoutInfo() {
    const el = document.getElementById('logout-info');
    if (!el) return;
    if (appState.user) {
        el.textContent = `\u5f53\u524d\u767b\u5f55\uff1a${getDisplayName(appState.user)}`;
    } else {
        el.textContent = '\u5f53\u524d\u672a\u767b\u5f55';
    }
}

function bindSuccessActions() {
    // success banner removed
}

function consumePendingUserPanelAction() {
    let action = '';
    try {
        action = sessionStorage.getItem(pendingUserPanelStorageKey) || '';
        sessionStorage.removeItem(pendingUserPanelStorageKey);
    } catch (e) {
        action = '';
    }
    if (action) {
        openUserPanel(action);
    }
}

function bindUserPanelTriggers() {
    document.querySelectorAll('[data-user-panel]').forEach(function (button) {
        button.addEventListener('click', function () {
            openUserPanel(this.getAttribute('data-user-panel'));
        });
    });

    window.addEventListener('museum:user-panel-request', function (event) {
        const action = event && event.detail ? event.detail.action : '';
        openUserPanel(action || 'open');
    });
}

function bindPasswordToggles() {
    document.querySelectorAll('[data-toggle-password]').forEach(function (btn) {
        btn.addEventListener('click', function () {
            const inputId = this.getAttribute('data-toggle-password');
            const input = document.getElementById(inputId);
            if (!input) return;
            const show = input.type === 'password';
            input.type = show ? 'text' : 'password';
            this.textContent = show ? '\u9690\u85cf' : '\u663e\u793a';
        });
    });
}

function fillProfileForm(user) {
    const usernameInput = document.getElementById('edit-username');
    const emailInput = document.getElementById('edit-email');
    const phoneInput = document.getElementById('edit-phone');
    if (usernameInput) usernameInput.value = user.displayName || user.username || '';
    if (emailInput) emailInput.value = user.email || '';
    if (phoneInput) phoneInput.value = user.phone || '';
}

async function loadCurrentUser() {
    if (!appState.token) {
        setUser(null);
        refreshUserPanels({ preferredTab: 'login' });
        return;
    }
    try {
        const user = await apiRequest('/auth/me');
        setUser(user);
        fillProfileForm(user);
        refreshUserPanels({ preferredTab: 'edit' });
    } catch (e) {
        setToken('');
        setUser(null);
        refreshUserPanels({ preferredTab: 'login' });
    }
}

function bindAuth() {
    const registerForm = document.getElementById('register-form');
    const loginForm = document.getElementById('login-form');
    const editForm = document.getElementById('edit-form');
    const logoutConfirm = document.getElementById('logout-confirm');
    const logoutCancel = document.getElementById('logout-cancel');
    const quickLogoutBtn = document.getElementById('quick-logout-btn');
    const logoutShowDetailBtn = document.getElementById('logout-show-detail');
    const editShowDetailBtn = document.getElementById('edit-show-detail');
    const globalShowDetailBtn = document.getElementById('global-show-detail');

    if (registerForm) {
        registerForm.addEventListener('submit', async function (e) {
            e.preventDefault();
            setFormStatus(registerForm, '');
            const username = document.getElementById('reg-username').value.trim();
            const password = document.getElementById('reg-password').value;
            const confirm = document.getElementById('reg-confirm').value;
            const email = document.getElementById('reg-email').value.trim();
            const phone = document.getElementById('reg-phone').value.trim();
            if (!username || !password) {
                setFormStatus(registerForm, '\u8bf7\u8f93\u5165\u7528\u6237\u540d\u548c\u5bc6\u7801', 'error');
                return;
            }
            if (password !== confirm) {
                setFormStatus(registerForm, '\u4e24\u6b21\u5bc6\u7801\u4e0d\u4e00\u81f4', 'error');
                return;
            }
            try {
                setSubmitting(registerForm, true);
                await apiRequest('/auth/register', {
                    method: 'POST',
                    body: { username, password, email, phone }
                });
                setFormStatus(registerForm, '\u6ce8\u518c\u6210\u529f\uff0c\u8bf7\u767b\u5f55', 'success');
                registerForm.reset();
                const loginInput = document.getElementById('login-username');
                if (loginInput) loginInput.value = username;
                switchUserTab('login');
            } catch (e) {
                setFormStatus(registerForm, e.message, 'error');
            } finally {
                setSubmitting(registerForm, false);
            }
        });
    }

    if (loginForm) {
        loginForm.addEventListener('submit', async function (e) {
            e.preventDefault();
            setFormStatus(loginForm, '');
            const username = document.getElementById('login-username').value.trim();
            const password = document.getElementById('login-password').value;
            if (!username || !password) {
                setFormStatus(loginForm, '\u8bf7\u8f93\u5165\u8d26\u53f7\u548c\u5bc6\u7801', 'error');
                return;
            }
            try {
                setSubmitting(loginForm, true);
                const data = await apiRequest('/auth/login', {
                    method: 'POST',
                    body: { username, password }
                });
                setToken(data.token);
                setUser(data.user);
                sessionStorage.setItem('museum_last_login_at', String(Date.now()));
                fillProfileForm(data.user);
                refreshUserPanels({
                    pulseStatus: true,
                    preferredTab: 'edit'
                });
                showLoginToast(`\u6b22\u8fce\u56de\u6765\uff0c${getDisplayName(data.user)}`);
                setFormStatus(loginForm, '\u767b\u5f55\u6210\u529f', 'success');
                loginForm.reset();
                switchUserTab('edit');
            } catch (e) {
                setFormStatus(loginForm, e.message, 'error');
            } finally {
                setSubmitting(loginForm, false);
            }
        });
    }

    if (editForm) {
        editForm.addEventListener('submit', async function (e) {
            e.preventDefault();
            setFormStatus(editForm, '');
            if (!appState.token) {
                setFormStatus(editForm, '\u8bf7\u5148\u767b\u5f55', 'error');
                return;
            }
            const displayName = document.getElementById('edit-username').value.trim();
            const password = document.getElementById('edit-password').value;
            const confirm = document.getElementById('edit-confirm').value;
            const email = document.getElementById('edit-email').value.trim();
            const phone = document.getElementById('edit-phone').value.trim();
            if (password && password !== confirm) {
                setFormStatus(editForm, '\u4e24\u6b21\u5bc6\u7801\u4e0d\u4e00\u81f4', 'error');
                return;
            }
            try {
                setSubmitting(editForm, true);
                const user = await apiRequest('/auth/profile', {
                    method: 'PUT',
                    body: { displayName, password: password || null, email, phone }
                });
                setUser(user);
                fillProfileForm(user);
                refreshUserPanels({});
                showLoginToast('\u7528\u6237\u8D44\u6599\u5DF2\u66F4\u65B0');
                setFormStatus(editForm, '\u4fee\u6539\u6210\u529f', 'success');
                document.getElementById('edit-password').value = '';
                document.getElementById('edit-confirm').value = '';
            } catch (e) {
                setFormStatus(editForm, e.message, 'error');
            } finally {
                setSubmitting(editForm, false);
            }
        });
    }

    if (logoutCancel) {
        logoutCancel.addEventListener('click', function () {
            switchUserTab(appState.user ? 'edit' : 'login');
        });
    }

    if (logoutConfirm) {
        logoutConfirm.addEventListener('click', async function () {
            const logoutPanel = document.getElementById('logout');
            setFormStatus(logoutPanel, '');
            this.disabled = true;
            try {
                const ok = await performAccountDelete(logoutPanel);
                if (ok) {
                    showLoginToast('\u8d26\u53f7\u5df2\u6ce8\u9500');
                }
            } finally {
                this.disabled = false;
            }
            switchUserTab('login');
        });
    }

    if (quickLogoutBtn) {
        quickLogoutBtn.addEventListener('click', async function () {
            const detailCard = document.getElementById('user-detail-card');
            if (!detailCard) return;
            setFormStatus(detailCard, '');
            this.disabled = true;
            try {
                const ok = await performLogout(detailCard);
                if (ok) {
                    showLoginToast('\u60A8\u5DF2\u5B89\u5168\u9000\u51FA');
                    switchUserTab('login');
                }
            } finally {
                this.disabled = false;
            }
        });
    }
    if (logoutShowDetailBtn) {
        logoutShowDetailBtn.addEventListener('click', function () {
            showUserDetailPanel(document.getElementById('logout'));
        });
    }

    if (editShowDetailBtn) {
        editShowDetailBtn.addEventListener('click', function () {
            showUserDetailPanel(document.getElementById('edit-form'));
        });
    }

    if (globalShowDetailBtn) {
        globalShowDetailBtn.addEventListener('click', function () {
            const active = globalShowDetailBtn.classList.contains('active');
            if (active) {
                hideUserDetailPanel(true);
                return;
            }
            showUserDetailPanel(getUserAuthModal());
        });
    }
}

function bindUserTabs() {
    const root = getUserPanelRoot();
    root.querySelectorAll('.tab-btn[data-tab]').forEach(function (button) {
        button.addEventListener('click', function () {
            const tabId = this.getAttribute('data-tab');
            switchUserTab(tabId);
        });
    });
}

async function initUserPage() {
    ensureUserAuthModal();
    initBase();
    bindUserPanelTriggers();
    bindUserTabs();
    bindAuth();
    bindSuccessActions();
    bindPasswordToggles();
    syncAuthTabs('login');
    await loadCurrentUser();
    consumePendingUserPanelAction();
}

document.addEventListener('DOMContentLoaded', initUserPage);














