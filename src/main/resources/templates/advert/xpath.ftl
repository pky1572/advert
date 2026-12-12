<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>可视化 XPath 取点 - advert</title>
    <style>
        * { box-sizing: border-box; }
        body {
            margin: 0;
            background: #eef1f6;
            color: #202632;
            font: 14px/1.6 -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Microsoft YaHei", Arial, sans-serif;
        }
        header {
            height: 58px;
            background: #1f2a44;
            color: #fff;
            display: flex;
            align-items: center;
            padding: 0 20px;
            gap: 16px;
        }
        header h1 { font-size: 17px; margin: 0; font-weight: 600; }
        header .sub { color: #9fb0cc; font-size: 12px; }
        header a { color: #cfe0ff; text-decoration: none; margin-left: auto; font-size: 13px; }
        .layout {
            display: grid;
            grid-template-columns: 270px minmax(420px, 1fr) 370px;
            gap: 12px;
            padding: 12px;
            height: calc(100vh - 58px);
        }
        .card {
            background: #fff;
            border: 1px solid #dfe4ec;
            border-radius: 8px;
            padding: 12px;
            min-height: 0;
        }
        .col { display: flex; flex-direction: column; gap: 12px; min-height: 0; }
        .card h2 { font-size: 13px; margin: 0 0 10px; color: #46536b; font-weight: 600; }
        label { font-size: 12px; color: #5b677d; display: block; margin-bottom: 4px; }
        input[type=text], input[type=number], select, textarea {
            width: 100%;
            border: 1px solid #ccd4e0;
            border-radius: 5px;
            padding: 7px 8px;
            font: inherit;
            background: #fff;
            color: #202632;
        }
        textarea { font-family: Consolas, Monaco, monospace; font-size: 12px; resize: vertical; }
        button, .btn {
            border: 1px solid #c8d1df;
            background: #f8fafc;
            color: #263247;
            border-radius: 5px;
            padding: 6px 11px;
            font: inherit;
            font-size: 13px;
            cursor: pointer;
            white-space: nowrap;
        }
        button:hover, .btn:hover { background: #eef3fb; }
        button.primary { background: #2563eb; border-color: #2563eb; color: #fff; }
        button.primary:hover { background: #1d4ed8; }
        button.danger { color: #b42318; border-color: #f0b7b0; background: #fff5f4; }
        button:disabled { opacity: .5; cursor: not-allowed; }
        .row { display: flex; gap: 8px; align-items: flex-end; }
        .row > * { min-width: 0; }
        .row .grow { flex: 1; }
        .urlbar { display: flex; gap: 8px; }
        .urlbar input { flex: 1; }
        .toolbar { display: flex; gap: 6px; flex-wrap: wrap; align-items: center; margin-top: 9px; }
        .toolbar .spacer { flex: 1; }
        .toolbar input[type=number] { width: 90px; }
        .stage-wrap { position: relative; flex: 1; min-height: 260px; background: #2b3242; border-radius: 8px; overflow: auto; }
        .stage { position: relative; display: inline-block; min-width: 100%; min-height: 100%; }
        #shot { display: block; width: 100%; height: auto; user-select: none; cursor: crosshair; }
        #marker {
            position: absolute;
            border: 2px solid #ff2d2d;
            background: rgba(255, 45, 45, .16);
            pointer-events: none;
            display: none;
            box-shadow: 0 0 0 1px #fff inset;
        }
        #empty {
            position: absolute;
            inset: 0;
            display: flex;
            align-items: center;
            justify-content: center;
            color: #9aa8bf;
            font-size: 13px;
            text-align: center;
            padding: 24px;
        }
        #loading {
            position: absolute;
            inset: 0;
            background: rgba(24, 31, 45, .55);
            color: #fff;
            display: none;
            align-items: center;
            justify-content: center;
            font-size: 13px;
            z-index: 5;
        }
        #loading.on { display: flex; }
        .status {
            margin-top: 8px;
            font-size: 12px;
            color: #5b677d;
            min-height: 20px;
            word-break: break-all;
        }
        .status.err { color: #b42318; }
        .status.ok { color: #067647; }
        .radio-group { display: flex; flex-direction: column; gap: 6px; margin-bottom: 10px; }
        .radio-group label {
            display: flex;
            align-items: center;
            gap: 7px;
            margin: 0;
            padding: 6px 8px;
            border: 1px solid #e0e5ee;
            border-radius: 5px;
            cursor: pointer;
            font-size: 13px;
            color: #263247;
        }
        .radio-group input { width: auto; }
        .radio-group label.active { border-color: #2563eb; background: #f2f6ff; }
        .kv { font-size: 12px; display: grid; grid-template-columns: 72px 1fr; gap: 3px 8px; }
        .kv dt { color: #7a8699; }
        .kv dd { margin: 0; word-break: break-all; }
        pre.html {
            margin: 6px 0 0;
            padding: 7px;
            background: #f6f8fb;
            border: 1px solid #e4e9f1;
            border-radius: 5px;
            max-height: 110px;
            overflow: auto;
            font-size: 11px;
            white-space: pre-wrap;
            word-break: break-all;
        }
        .hint { font-size: 11px; color: #8a95a8; margin-top: 6px; }
        .list { overflow: auto; flex: 1; min-height: 0; border-top: 1px solid #edf0f5; }
        .item { padding: 8px 2px; border-bottom: 1px solid #edf0f5; }
        .item .title { font-size: 12px; font-weight: 600; color: #39465c; }
        .item .xp { font-family: Consolas, Monaco, monospace; font-size: 11px; color: #5e6b80; word-break: break-all; margin: 3px 0; }
        .item .ops { display: flex; gap: 5px; flex-wrap: wrap; }
        .item .ops button { padding: 2px 7px; font-size: 11px; }
        .empty-list { color: #9aa5b6; font-size: 12px; padding: 10px 0; }
        .bookmarklet-box {
            border: 1px dashed #c7d2e4;
            background: #f8fbff;
            border-radius: 6px;
            padding: 10px;
            font-size: 12px;
            color: #4c5a71;
        }
        #bmLink { display: inline-block; margin: 7px 0; padding: 7px 14px; background: #0f766e; color: #fff; border-radius: 5px; text-decoration: none; font-weight: 600; }
        #bmCode { height: 62px; font-size: 10px; }
        details summary { cursor: pointer; font-size: 12px; color: #46536b; }
        @media (max-width: 1280px) {
            .layout { grid-template-columns: 230px 1fr 330px; }
        }
        @media (max-width: 980px) {
            .layout { display: flex; flex-direction: column; height: auto; }
            .stage-wrap { height: 60vh; }
        }
    </style>
</head>
<body>
<header>
    <h1>可视化 XPath 取点</h1>
    <span class="sub">截图点击 → 自动生成唯一 XPath → 一键保存到定位配置</span>
    <a href="/">返回首页</a>
</header>

<div class="layout">
    <div class="col">
        <div class="card">
            <h2>1. 打开页面</h2>
            <label for="website">所属网站（保存目标）</label>
            <select id="website">
                <#if websiteList?? && (websiteList?size > 0)>
                    <#list websiteList as site>
                        <option value="${site.websiteid?c}">${site.websitename?html} - ${site.websiteurl?html}</option>
                    </#list>
                <#else>
                    <option value="">暂无网站，请先在网站管理中新增</option>
                </#if>
            </select>
            <div style="height:8px"></div>
            <label for="url">要取点的网址（支持登录后的内网地址）</label>
            <div class="urlbar">
                <input type="text" id="url" placeholder="https://example.com/list">
                <button class="primary" id="openBtn">打开</button>
            </div>
            <div class="hint">服务端使用项目内置 headless Chrome 打开并截图，登录态页面请把 Cookie 配置在浏览器 profile 中，或使用右下角书签工具。</div>
        </div>

        <div class="card" style="display:flex; flex-direction:column; min-height:0; flex:1;">
            <h2>已有定位 / 标题容器</h2>
            <div class="list" id="configList"><div class="empty-list">选择网站后加载</div></div>
        </div>

        <div class="card">
            <h2>登录态兜底：书签小工具</h2>
            <div class="bookmarklet-box">
                <div>在自己已登录的浏览器里打开目标网页，点击下面书签后，鼠标悬停高亮、点击元素即可生成 XPath 并复制。</div>
                <a id="bmLink" href="javascript:void(0)">XPath 取点书签</a>
                <div>把上面的链接拖到浏览器书签栏即可使用。</div>
                <details style="margin-top:8px">
                    <summary>复制书签代码（手动新建书签）</summary>
                    <textarea id="bmCode" readonly></textarea>
                </details>
            </div>
        </div>
    </div>

    <div class="col">
        <div class="card" style="display:flex; flex-direction:column; flex:1; min-height:0;">
            <div class="urlbar">
                <input type="text" id="url2" placeholder="也可以在这里输入网址后回车">
                <button id="openBtn2">打开</button>
            </div>
            <div class="toolbar">
                <button id="backBtn" disabled>后退</button>
                <button id="refreshBtn" disabled>刷新</button>
                <button id="topBtn" disabled>回到顶部</button>
                <button id="upBtn" disabled>向上 500</button>
                <button id="downBtn" disabled>向下 500</button>
                <button id="bottomBtn" disabled>滚到底部</button>
                <span class="spacer"></span>
                <input type="number" id="scrollY" placeholder="Y" min="0">
                <button id="gotoBtn" disabled>跳转</button>
            </div>
            <div class="stage-wrap" id="stageWrap">
                <div class="stage" id="stage">
                    <img id="shot" alt="页面截图" style="display:none">
                    <div id="marker"></div>
                    <div id="empty">输入网址并点击“打开”，服务端会返回网页截图</div>
                </div>
                <div id="loading">正在加载页面并截图，请稍候…</div>
            </div>
            <div class="status" id="status">未开始</div>
        </div>
    </div>

    <div class="col">
        <div class="card">
            <h2>2. 选择并确认 XPath</h2>
            <div class="radio-group" id="targetGroup">
                <label class="active"><input type="radio" name="target" value="region" checked>截图位置 <code>position.region</code></label>
                <label><input type="radio" name="target" value="scrollarea">滚动区域 <code>position.scrollarea</code></label>
                <label><input type="radio" name="target" value="divtitle">标题容器 <code>reptile.divtitle</code></label>
            </div>
            <label for="locationSelect">写入哪条定位记录</label>
            <select id="locationSelect">
                <option value="">＋ 新建定位（仅截图位置 / 滚动区域）</option>
            </select>
            <div style="height:8px"></div>
            <label for="level">定位级别 level（新建定位时使用，可留空）</label>
            <input type="text" id="level" placeholder="例如：列表页">
            <div style="height:8px"></div>
            <label for="xpath">XPath（可手工微调）</label>
            <textarea id="xpath" rows="4" placeholder="在左侧截图上点击目标位置，或手工输入 XPath"></textarea>
            <div class="toolbar">
                <button id="validateBtn" disabled>校验唯一性</button>
                <button id="copyBtn" disabled>复制</button>
                <span class="spacer"></span>
                <button class="primary" id="saveBtn" disabled>保存配置</button>
            </div>
            <div class="status" id="panelStatus"></div>
        </div>

        <div class="card" style="flex:1; min-height:0; overflow:auto;">
            <h2>3. 命中元素信息</h2>
            <div id="elementInfo"><div class="empty-list">点击截图后显示</div></div>
        </div>
    </div>
</div>

<script>
(function () {
    'use strict';

    var state = {
        sessionId: null,
        websiteid: null,
        viewW: 0,
        viewH: 0,
        positions: [],
        reptiles: [],
        xpath: '',
        target: 'region'
    };

    var $ = function (id) { return document.getElementById(id); };
    var shot = $('shot');
    var marker = $('marker');
    var stage = $('stage');
    var statusEl = $('status');
    var panelStatus = $('panelStatus');

    function setStatus(el, text, kind) {
        el.textContent = text || '';
        el.className = 'status' + (kind ? ' ' + kind : '');
    }

    function api(path, body) {
        var opts = { method: body === undefined ? 'GET' : 'POST', headers: {} };
        if (body !== undefined) {
            opts.headers['Content-Type'] = 'application/json';
            opts.body = JSON.stringify(body);
        }
        return fetch('xpath/api/' + path, opts).then(function (response) {
            return response.text().then(function (text) {
                var data;
                try { data = text ? JSON.parse(text) : {}; }
                catch (e) { throw new Error('服务端返回非 JSON：' + text.substring(0, 200)); }
                if (!response.ok || data.success === false) {
                    throw new Error(data.message || ('请求失败 HTTP ' + response.status));
                }
                return data;
            });
        });
    }

    function setBusy(busy, text) {
        $('loading').className = busy ? 'on' : '';
        if (text) { $('loading').textContent = text; }
        var buttons = ['openBtn', 'openBtn2', 'backBtn', 'refreshBtn', 'topBtn', 'upBtn', 'downBtn', 'bottomBtn', 'gotoBtn'];
        for (var i = 0; i < buttons.length; i++) {
            var b = $(buttons[i]);
            if (!b) { continue; }
            if (busy) { b.disabled = true; }
        }
        if (!busy) { refreshButtonState(); }
    }

    function refreshButtonState() {
        var has = !!state.sessionId;
        ['backBtn', 'refreshBtn', 'topBtn', 'upBtn', 'downBtn', 'bottomBtn', 'gotoBtn'].forEach(function (id) {
            $(id).disabled = !has;
        });
        $('openBtn').disabled = false;
        $('openBtn2').disabled = false;
        $('validateBtn').disabled = !has;
        $('copyBtn').disabled = !state.xpath;
        $('saveBtn').disabled = !state.xpath;
    }

    function showShot(data) {
        if (data.sessionId) { state.sessionId = data.sessionId; }
        state.viewW = Number(data.viewportWidth) || state.viewW;
        state.viewH = Number(data.viewportHeight) || state.viewH;
        if (data.screenshot) {
            shot.src = data.screenshot;
            shot.style.display = 'block';
            $('empty').style.display = 'none';
        }
        marker.style.display = 'none';
        var scrollY = data.scrollY === undefined ? 0 : data.scrollY;
        var docH = data.documentHeight === undefined ? state.viewH : data.documentHeight;
        setStatus(statusEl, '已加载：' + (data.title || '') + '　滚动 ' + Math.round(scrollY) + ' / ' + Math.round(docH)
            + '　视口 ' + Math.round(state.viewW) + '×' + Math.round(state.viewH));
        refreshButtonState();
    }

    function openPage() {
        var url = ($('url').value || $('url2').value || '').trim();
        if (!url) { setStatus(statusEl, '请先输入网址', 'err'); return; }
        $('url').value = url;
        $('url2').value = url;
        setBusy(true);
        setStatus(statusEl, '正在打开页面并截图…');
        api('open', { url: url }).then(function (data) {
            showShot(data);
        }).catch(function (err) {
            setStatus(statusEl, err.message, 'err');
        }).then(function () { setBusy(false); });
    }

    function postSession(path) {
        if (!state.sessionId) { setStatus(statusEl, '请先打开页面', 'err'); return; }
        setBusy(true);
        api(path, { sessionId: state.sessionId }).then(function (data) {
            showShot(data);
        }).catch(function (err) {
            setStatus(statusEl, err.message, 'err');
        }).then(function () { setBusy(false); });
    }

    function scrollTo(body) {
        if (!state.sessionId) { setStatus(statusEl, '请先打开页面', 'err'); return; }
        body.sessionId = state.sessionId;
        setBusy(true);
        api('scroll', body).then(function (data) {
            showShot(data);
        }).catch(function (err) {
            setStatus(statusEl, err.message, 'err');
        }).then(function () { setBusy(false); });
    }

    function showMarker(rect) {
        if (!rect) { marker.style.display = 'none'; return; }
        var imgRect = shot.getBoundingClientRect();
        var stageRect = stage.getBoundingClientRect();
        var sx = imgRect.width / (state.viewW || imgRect.width);
        var sy = imgRect.height / (state.viewH || imgRect.height);
        marker.style.left = (imgRect.left - stageRect.left + rect.x * sx) + 'px';
        marker.style.top = (imgRect.top - stageRect.top + rect.y * sy) + 'px';
        marker.style.width = Math.max(2, rect.width * sx) + 'px';
        marker.style.height = Math.max(2, rect.height * sy) + 'px';
        marker.style.display = 'block';
    }

    function renderElementInfo(data) {
        if (!data || !data.found) {
            $('elementInfo').innerHTML = '<div class="empty-list">' + escapeHtml((data && data.message) || '未命中元素') + '</div>';
            return;
        }
        var html = '<dl class="kv">'
            + '<dt>标签</dt><dd>' + escapeHtml(data.tag || '') + '</dd>'
            + '<dt>id</dt><dd>' + escapeHtml(data.id || '-') + '</dd>'
            + '<dt>class</dt><dd>' + escapeHtml(data.className || '-') + '</dd>'
            + '<dt>name</dt><dd>' + escapeHtml(data.name || '-') + '</dd>'
            + '<dt>文本</dt><dd>' + escapeHtml(data.text || '-') + '</dd>'
            + '<dt>命中数</dt><dd>' + escapeHtml(String(data.count)) + '</dd>'
            + '</dl>';
        if (data.outerHtml) {
            html += '<pre class="html">' + escapeHtml(data.outerHtml) + '</pre>';
        }
        $('elementInfo').innerHTML = html;
    }

    function escapeHtml(value) {
        return String(value === undefined || value === null ? '' : value)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    function pickAt(event) {
        if (!state.sessionId) { return; }
        var imgRect = shot.getBoundingClientRect();
        if (event.clientX < imgRect.left || event.clientX > imgRect.right
            || event.clientY < imgRect.top || event.clientY > imgRect.bottom) {
            return;
        }
        var x = (event.clientX - imgRect.left) * (state.viewW / imgRect.width);
        var y = (event.clientY - imgRect.top) * (state.viewH / imgRect.height);
        setBusy(true);
        setStatus(statusEl, '正在计算 XPath…');
        api('pick', { sessionId: state.sessionId, x: x, y: y }).then(function (data) {
            if (!data.found) {
                setStatus(statusEl, data.message || '该位置没有元素', 'err');
                renderElementInfo(data);
                return;
            }
            state.xpath = data.xpath || '';
            $('xpath').value = state.xpath;
            showMarker(data.rect);
            renderElementInfo(data);
            setStatus(statusEl, data.warning
                ? data.warning
                : '已生成 XPath，唯一命中 ' + data.count + ' 个元素，可手工微调后保存',
                data.warning ? 'err' : (data.count === 1 ? 'ok' : 'err'));
            setStatus(panelStatus, '点击“校验唯一性”可复核手工修改后的 XPath');
            refreshButtonState();
        }).catch(function (err) {
            setStatus(statusEl, err.message, 'err');
        }).then(function () { setBusy(false); });
    }

    function validate() {
        var xpath = ($('xpath').value || '').trim();
        if (!xpath) { setStatus(panelStatus, 'XPath 不能为空', 'err'); return; }
        if (!state.sessionId) { setStatus(panelStatus, '请先打开页面', 'err'); return; }
        setBusy(true);
        api('resolve', { sessionId: state.sessionId, xpath: xpath }).then(function (data) {
            state.xpath = xpath;
            if (data.valid && data.count === 1) {
                setStatus(panelStatus, '校验通过：唯一命中 1 个元素', 'ok');
                showMarker(data.rect);
                renderElementInfo({ found: true, tag: data.tag, id: data.id, className: data.className,
                    name: data.name, text: data.text, count: data.count, outerHtml: data.outerHtml });
            } else if (data.valid) {
                setStatus(panelStatus, '语法正确，但命中 ' + data.count + ' 个元素，建议继续微调', 'err');
                showMarker(data.rect);
                renderElementInfo({ found: true, tag: data.tag, id: data.id, className: data.className,
                    name: data.name, text: data.text, count: data.count, outerHtml: data.outerHtml });
            } else {
                setStatus(panelStatus, 'XPath 无效：' + (data.message || ''), 'err');
                marker.style.display = 'none';
            }
            refreshButtonState();
        }).catch(function (err) {
            setStatus(panelStatus, err.message, 'err');
        }).then(function () { setBusy(false); });
    }

    function copyText(text) {
        if (navigator.clipboard && navigator.clipboard.writeText) {
            return navigator.clipboard.writeText(text);
        }
        return new Promise(function (resolve, reject) {
            var ta = document.createElement('textarea');
            ta.value = text;
            ta.style.position = 'fixed';
            ta.style.opacity = '0';
            document.body.appendChild(ta);
            ta.select();
            try {
                document.execCommand('copy') ? resolve() : reject(new Error('复制失败'));
            } catch (e) { reject(e); }
            document.body.removeChild(ta);
        });
    }

    function save() {
        var xpath = ($('xpath').value || '').trim();
        if (!xpath) { setStatus(panelStatus, 'XPath 不能为空', 'err'); return; }
        if (!state.websiteid) { setStatus(panelStatus, '请先选择所属网站', 'err'); return; }
        var loc = $('locationSelect').value;
        if (state.target === 'divtitle' && !loc) {
            setStatus(panelStatus, '保存标题容器前，请选择一条已存在的定位记录', 'err');
            return;
        }
        var payload = {
            websiteid: Number(state.websiteid),
            locationid: loc ? Number(loc) : null,
            target: state.target,
            xpath: xpath,
            level: ($('level').value || '').trim()
        };
        setBusy(true);
        api('save', payload).then(function (data) {
            setStatus(panelStatus, data.message + (data.created ? '（已新建记录）' : '（已更新记录）'), 'ok');
            loadPositions(data.locationid);
        }).catch(function (err) {
            setStatus(panelStatus, '保存失败：' + err.message, 'err');
        }).then(function () { setBusy(false); });
    }

    function loadPositions(selectId) {
        if (!state.websiteid) { return; }
        api('positions?websiteid=' + encodeURIComponent(state.websiteid)).then(function (data) {
            state.positions = data.positions || [];
            state.reptiles = data.reptiles || [];
            renderConfigList();
            renderLocationOptions(selectId);
        }).catch(function (err) {
            $('configList').innerHTML = '<div class="empty-list">加载失败：' + escapeHtml(err.message) + '</div>';
        });
    }

    function reptileFor(locationid) {
        for (var i = 0; i < state.reptiles.length; i++) {
            if (Number(state.reptiles[i].locationid) === Number(locationid)) { return state.reptiles[i]; }
        }
        return null;
    }

    function renderLocationOptions(selectId) {
        var sel = $('locationSelect');
        var current = selectId ? String(selectId) : sel.value;
        var html = '<option value="">＋ 新建定位（仅截图位置 / 滚动区域）</option>';
        for (var i = 0; i < state.positions.length; i++) {
            var p = state.positions[i];
            html += '<option value="' + p.locationid + '">#' + p.locationid
                + (p.level ? ' · ' + escapeHtml(p.level) : '') + '</option>';
        }
        sel.innerHTML = html;
        if (current) {
            sel.value = current;
            if (sel.value !== current) { sel.value = ''; }
        }
    }

    function renderConfigList() {
        var box = $('configList');
        if (!state.positions.length) {
            box.innerHTML = '<div class="empty-list">该网站还没有定位记录，直接在右侧保存即可新建</div>';
            return;
        }
        var html = '';
        for (var i = 0; i < state.positions.length; i++) {
            var p = state.positions[i];
            var r = reptileFor(p.locationid);
            html += '<div class="item">';
            html += '<div class="title">#' + p.locationid + (p.level ? ' · ' + escapeHtml(p.level) : '') + '</div>';
            html += '<div class="xp">region: ' + escapeHtml(p.region || '（空）') + '</div>';
            html += '<div class="xp">scrollarea: ' + escapeHtml(p.scrollarea || '（空）') + '</div>';
            html += '<div class="xp">divtitle: ' + escapeHtml(r && r.divtitle ? r.divtitle : '（空）') + '</div>';
            html += '<div class="ops">';
            if (p.region) {
                html += '<button data-loc="' + p.locationid + '" data-target="region" data-xp="' + escapeHtml(p.region) + '">载入截图位置</button>';
            }
            if (p.scrollarea) {
                html += '<button data-loc="' + p.locationid + '" data-target="scrollarea" data-xp="' + escapeHtml(p.scrollarea) + '">载入滚动区域</button>';
            }
            if (r && r.divtitle) {
                html += '<button data-loc="' + p.locationid + '" data-target="divtitle" data-xp="' + escapeHtml(r.divtitle) + '">载入标题容器</button>';
            }
            html += '</div></div>';
        }
        box.innerHTML = html;
    }

    function selectTarget(target) {
        state.target = target;
        var labels = document.querySelectorAll('#targetGroup label');
        for (var i = 0; i < labels.length; i++) {
            var radio = labels[i].querySelector('input');
            var on = radio.value === target;
            radio.checked = on;
            labels[i].className = on ? 'active' : '';
        }
    }

    // 事件绑定
    $('openBtn').addEventListener('click', openPage);
    $('openBtn2').addEventListener('click', openPage);
    $('url2').addEventListener('keydown', function (e) { if (e.key === 'Enter') { openPage(); } });
    $('url').addEventListener('keydown', function (e) { if (e.key === 'Enter') { openPage(); } });
    $('backBtn').addEventListener('click', function () { postSession('back'); });
    $('refreshBtn').addEventListener('click', function () { postSession('refresh'); });
    $('topBtn').addEventListener('click', function () { scrollTo({ y: 0 }); });
    $('upBtn').addEventListener('click', function () { scrollTo({ dy: -500 }); });
    $('downBtn').addEventListener('click', function () { scrollTo({ dy: 500 }); });
    $('bottomBtn').addEventListener('click', function () { scrollTo({ y: 100000000 }); });
    $('gotoBtn').addEventListener('click', function () {
        var y = Number($('scrollY').value || 0);
        scrollTo({ y: y });
    });
    shot.addEventListener('click', pickAt);
    $('validateBtn').addEventListener('click', validate);
    $('copyBtn').addEventListener('click', function () {
        var xpath = ($('xpath').value || '').trim();
        if (!xpath) { return; }
        copyText(xpath).then(function () {
            setStatus(panelStatus, 'XPath 已复制到剪贴板', 'ok');
        }).catch(function () {
            setStatus(panelStatus, '复制失败，请手工选中文本复制', 'err');
        });
    });
    $('saveBtn').addEventListener('click', save);
    $('xpath').addEventListener('input', function () {
        state.xpath = $('xpath').value.trim();
        $('copyBtn').disabled = !state.xpath;
        $('saveBtn').disabled = !state.xpath;
    });

    $('targetGroup').addEventListener('change', function (e) {
        if (e.target && e.target.name === 'target') {
            selectTarget(e.target.value);
            if (state.target === 'divtitle') {
                var sel = $('locationSelect');
                if (!sel.value && state.positions.length) { sel.value = String(state.positions[0].locationid); }
                if (!state.positions.length) {
                    setStatus(panelStatus, '保存标题容器前，请先在“截图位置”保存一条定位记录', 'err');
                }
            }
        }
    });

    $('locationSelect').addEventListener('change', function () {
        var id = $('locationSelect').value;
        if (!id) { return; }
        for (var i = 0; i < state.positions.length; i++) {
            if (String(state.positions[i].locationid) === id) {
                var p = state.positions[i];
                if (state.target === 'region' && p.region) { $('xpath').value = p.region; }
                if (state.target === 'scrollarea' && p.scrollarea) { $('xpath').value = p.scrollarea; }
                if (state.target === 'divtitle') {
                    var r = reptileFor(p.locationid);
                    if (r && r.divtitle) { $('xpath').value = r.divtitle; }
                }
                state.xpath = $('xpath').value;
                refreshButtonState();
                break;
            }
        }
    });

    $('configList').addEventListener('click', function (e) {
        var btn = e.target.closest ? e.target.closest('button[data-loc]') : null;
        if (!btn) { return; }
        var loc = btn.getAttribute('data-loc');
        var target = btn.getAttribute('data-target');
        var xp = btn.getAttribute('data-xp');
        selectTarget(target);
        $('locationSelect').value = loc;
        $('xpath').value = xp;
        state.xpath = xp;
        var p = null;
        for (var i = 0; i < state.positions.length; i++) {
            if (String(state.positions[i].locationid) === String(loc)) { p = state.positions[i]; break; }
        }
        if (p) { $('level').value = p.level || ''; }
        refreshButtonState();
        setStatus(panelStatus, '已载入 #' + loc + ' 的 ' + target + ' 配置', 'ok');
    });

    $('website').addEventListener('change', function () {
        state.websiteid = $('website').value;
        $('locationSelect').value = '';
        loadPositions('');
    });

    // 初始化网站
    (function init() {
        var sel = $('website');
        if (sel.value) {
            state.websiteid = sel.value;
            loadPositions('');
        }
        // 用网站默认地址填充一下，方便直接打开
        var first = sel.options[sel.selectedIndex];
        if (first && first.text && first.text.indexOf(' - http') > 0) {
            var guess = first.text.substring(first.text.indexOf(' - http') + 3).trim();
            $('url').value = guess;
            $('url2').value = guess;
        }
        refreshButtonState();
    })();

    /* ------------------------- 书签小工具 ------------------------- */
    function buildBookmarklet() {
        if (window.__xpathPickerActive) { window.__xpathPickerStop(); return; }
        var doc = document;
        var overlay = doc.createElement('div');
        overlay.style.cssText = 'position:fixed;z-index:2147483646;pointer-events:none;border:2px solid #e11d48;background:rgba(225,29,72,.14);box-sizing:border-box;display:none;';
        var panel = doc.createElement('div');
        panel.setAttribute('data-xpath-picker', '1');
        panel.style.cssText = 'position:fixed;right:16px;bottom:16px;z-index:2147483647;width:440px;max-width:calc(100vw - 32px);background:#fff;color:#202632;border:1px solid #cfd8e6;border-radius:8px;box-shadow:0 12px 40px rgba(15,23,42,.3);font:13px/1.5 -apple-system,BlinkMacSystemFont,"Segoe UI","Microsoft YaHei",Arial,sans-serif;padding:14px;display:none;';
        panel.innerHTML = '<div style="font-weight:600;font-size:14px;margin-bottom:8px">XPath 取点（书签工具）</div>'
            + '<textarea readonly style="width:100%;height:78px;box-sizing:border-box;font:12px/1.4 Consolas,Monaco,monospace;padding:7px;border:1px solid #cfd8e6;border-radius:5px;color:#111"></textarea>'
            + '<div style="margin-top:8px;display:flex;gap:8px;align-items:center"><button type="button" data-act="copy" style="background:#2563eb;color:#fff;border:0;border-radius:5px;padding:7px 14px;cursor:pointer">复制</button>'
            + '<button type="button" data-act="close" style="background:#f3f5f9;color:#334155;border:1px solid #cfd8e6;border-radius:5px;padding:7px 14px;cursor:pointer">关闭</button>'
            + '<span data-role="hint" style="font-size:12px;color:#64748b"></span></div>'
            + '<div style="font-size:11px;color:#94a3b8;margin-top:7px">按 Esc 退出。点击目标元素即可生成唯一 XPath。</div>';
        var ta = panel.querySelector('textarea');
        var hint = panel.querySelector('[data-role="hint"]');
        var current = null;

        function count(xp) {
            try { return doc.evaluate(xp, doc, null, 7, null).snapshotLength; }
            catch (e) { return -1; }
        }
        function lit(v) {
            if (v === null || v === undefined) { return null; }
            v = String(v);
            if (v.indexOf("'") < 0) { return "'" + v + "'"; }
            if (v.indexOf('"') < 0) { return '"' + v + '"'; }
            return null;
        }
        function seg(el) {
            var tag = el.tagName.toLowerCase();
            if (tag === 'html' || tag === 'body') { return tag; }
            var i = 1, s = el;
            while ((s = s.previousElementSibling)) { if (s.tagName === el.tagName) { i++; } }
            return tag + '[' + i + ']';
        }
        function raw(el) {
            var parts = [];
            while (el && el.nodeType === 1) { parts.unshift(seg(el)); el = el.parentElement; }
            return '/' + parts.join('/');
        }
        function tokens(el) {
            var v = el.getAttribute('class');
            if (!v) { return []; }
            var arr = v.replace(/\s+/g, ' ').trim().split(' '), out = [];
            for (var i = 0; i < arr.length; i++) {
                if (arr[i] && arr[i].length <= 60 && arr[i].indexOf("'") < 0 && arr[i].indexOf('"') < 0) { out.push(arr[i]); }
            }
            return out;
        }
        function cseg(el, t) {
            return el.tagName.toLowerCase() + "[contains(concat(' ', normalize-space(@class), ' '), ' " + t + " ')]";
        }
        function classy(el) {
            var parts = [];
            while (el && el.nodeType === 1) {
                var tag = el.tagName.toLowerCase();
                if (tag === 'html' || tag === 'body') { parts.unshift(tag); }
                else {
                    var ts = tokens(el);
                    parts.unshift(ts.length ? cseg(el, ts[0]) : seg(el));
                }
                el = el.parentElement;
            }
            return '/' + parts.join('/');
        }
        function gen(el) {
            var tag = el.tagName.toLowerCase();
            var id = el.getAttribute('id');
            if (id) {
                var il = lit(id);
                if (il) {
                    var ip = '//*[@id=' + il + ']';
                    if (count(ip) === 1) { return ip; }
                }
            }
            var names = ['name', 'data-testid', 'data-test', 'data-id', 'data-qa', 'aria-label', 'title', 'alt', 'placeholder', 'href'];
            for (var i = 0; i < names.length; i++) {
                var v = el.getAttribute(names[i]);
                if (v && v.length <= 120) {
                    var vl = lit(v);
                    if (vl) {
                        var ap = '//' + tag + '[@' + names[i] + '=' + vl + ']';
                        if (count(ap) === 1) { return ap; }
                    }
                }
            }
            var anc = el.parentElement;
            while (anc) {
                var aid = anc.getAttribute('id');
                if (aid) {
                    var al = lit(aid);
                    if (al) {
                        var root = '//*[@id=' + al + ']';
                        if (count(root) === 1) {
                            var rel = [], c = el;
                            while (c && c !== anc) {
                                var ct = c.tagName.toLowerCase(), cts = tokens(c);
                                rel.unshift(ct !== 'html' && ct !== 'body' && cts.length ? cseg(c, cts[0]) : seg(c));
                                c = c.parentElement;
                            }
                            var rp = root + '/' + rel.join('/');
                            if (count(rp) === 1) { return rp; }
                        }
                    }
                }
                anc = anc.parentElement;
            }
            var cp = classy(el);
            if (count(cp) === 1) { return cp; }
            var par = el.parentElement;
            if (par) {
                var pp = raw(par), ets = tokens(el);
                for (var k = 0; k < ets.length; k++) {
                    var cand = pp + '/' + cseg(el, ets[k]);
                    if (count(cand) === 1) { return cand; }
                }
            }
            return raw(el);
        }
        function show(el) {
            var xp = gen(el);
            ta.value = xp;
            hint.textContent = '命中 ' + count(xp) + ' 个元素';
            panel.style.display = 'block';
            try {
                if (navigator.clipboard && navigator.clipboard.writeText) {
                    navigator.clipboard.writeText(xp).then(function () { hint.textContent += '，已复制'; }, function () {});
                }
            } catch (e) {}
            ta.focus();
            ta.select();
        }
        function move(e) {
            var el = doc.elementFromPoint(e.clientX, e.clientY);
            if (!el || panel.contains(el)) { return; }
            var r = el.getBoundingClientRect();
            overlay.style.left = r.left + 'px';
            overlay.style.top = r.top + 'px';
            overlay.style.width = Math.max(1, r.width) + 'px';
            overlay.style.height = Math.max(1, r.height) + 'px';
            overlay.style.display = 'block';
            current = el;
        }
        function click(e) {
            if (panel.contains(e.target)) { return; }
            var el = doc.elementFromPoint(e.clientX, e.clientY);
            if (!el) { return; }
            e.preventDefault();
            e.stopPropagation();
            current = el;
            show(el);
        }
        function key(e) {
            if (e.key === 'Escape') { stop(); }
        }
        function stop() {
            doc.removeEventListener('mousemove', move, true);
            doc.removeEventListener('click', click, true);
            doc.removeEventListener('keydown', key, true);
            window.removeEventListener('scroll', onScroll, true);
            if (overlay.parentNode) { overlay.parentNode.removeChild(overlay); }
            if (panel.parentNode) { panel.parentNode.removeChild(panel); }
            window.__xpathPickerActive = false;
            window.__xpathPickerStop = null;
        }
        function onScroll() {
            if (!current) { return; }
            var r = current.getBoundingClientRect();
            overlay.style.left = r.left + 'px';
            overlay.style.top = r.top + 'px';
            overlay.style.width = Math.max(1, r.width) + 'px';
            overlay.style.height = Math.max(1, r.height) + 'px';
        }
        panel.addEventListener('click', function (e) {
            var act = e.target && e.target.getAttribute ? e.target.getAttribute('data-act') : null;
            if (act === 'copy') {
                ta.select();
                try {
                    if (navigator.clipboard && navigator.clipboard.writeText) {
                        navigator.clipboard.writeText(ta.value).then(function () { hint.textContent = '已复制'; });
                    } else {
                        doc.execCommand('copy');
                        hint.textContent = '已复制';
                    }
                } catch (err) { hint.textContent = '复制失败，请手工复制'; }
            } else if (act === 'close') { stop(); }
        });
        doc.documentElement.appendChild(overlay);
        doc.documentElement.appendChild(panel);
        doc.addEventListener('mousemove', move, true);
        doc.addEventListener('click', click, true);
        doc.addEventListener('keydown', key, true);
        window.addEventListener('scroll', onScroll, true);
        window.__xpathPickerActive = true;
        window.__xpathPickerStop = stop;
        hint.textContent = '移动鼠标高亮元素，点击生成 XPath';
        panel.style.display = 'block';
    }

    try {
        var code = '(' + buildBookmarklet.toString() + ')()';
        var href = 'javascript:' + encodeURIComponent(code);
        $('bmLink').href = href;
        $('bmCode').value = href;
    } catch (e) {
        $('bmLink').href = 'javascript:void(0)';
    }
})();
</script>
</body>
</html>
