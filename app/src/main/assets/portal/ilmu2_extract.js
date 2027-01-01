(function () {
  var bridge = window.EelmooBridge;

  function send(type, payload) {
    if (bridge && typeof bridge.onPayload === 'function') {
      bridge.onPayload(type, JSON.stringify(payload));
    }
  }

  function installPromptGuard() {
    if (window.__eelmooPromptGuardInstalled) return;
    window.__eelmooPromptGuardInstalled = true;
    var promptPattern = /(already logged|another tab|logged in from|sudah login|tab lain|logout|keluar)/i;
    var originalConfirm = window.confirm;
    window.confirm = function (message) {
      if (promptPattern.test(String(message || ''))) {
        return false;
      }
      return originalConfirm ? originalConfirm.call(window, message) : false;
    };
    function dismiss() {
      var dialogs = document.querySelectorAll(
        '[role="dialog"], .modal, .moodle-dialogue, .yui3-chrome-widget'
      );
      for (var i = 0; i < dialogs.length; i++) {
        var dialog = dialogs[i];
        var text = (dialog.innerText || dialog.textContent || '');
        if (!promptPattern.test(text)) continue;
        var buttons = dialog.querySelectorAll('button, a, input[type="button"], input[type="submit"]');
        for (var j = 0; j < buttons.length; j++) {
          var label = (buttons[j].innerText || buttons[j].value || '').trim().toLowerCase();
          if (label === 'cancel' || label === 'batal') {
            buttons[j].click();
            return;
          }
        }
      }
    }
    if (document.body) {
      var observer = new MutationObserver(dismiss);
      observer.observe(document.body, { childList: true, subtree: true });
    }
    dismiss();
  }

  async function fetchText(path) {
    var response = await fetch(path, { credentials: 'include' });
    if (!response.ok) throw new Error('HTTP ' + response.status);
    return await response.text();
  }

  function parseDocument(html) {
    return new DOMParser().parseFromString(html, 'text/html');
  }

  function isLoginDocument(doc, url) {
    if (url && /\/login\//i.test(String(url))) return true;
    var body = doc && doc.body;
    if (body && body.classList && body.classList.contains('logged-out')) return true;
    var bodyText = body ? (body.textContent || '') : '';
    if (/guest access|you are not enrolled|not logged in/i.test(bodyText)) return true;
    if (doc && doc.querySelector) {
      var loginInfo = doc.querySelector('.logininfo');
      if (loginInfo && loginInfo.querySelector('a[href*="login"]') &&
          !loginInfo.querySelector('a[href*="logout"]')) {
        return true;
      }
    }
    var title = doc.querySelector ? (doc.querySelector('title') || {}).textContent || '' : '';
    if (/log in to the site/i.test(title)) return true;
    return !!(doc.querySelector && doc.querySelector('form#login, input[name="username"], input[name="password"]'));
  }

  function authError() {
    var error = new Error('AUTH_REQUIRED');
    error.code = 'AUTH_REQUIRED';
    return error;
  }

  function coursesFromDocument(doc) {
    var byId = new Map();
    if (!doc || !doc.querySelectorAll) return [];
    doc.querySelectorAll('a[href*="/course/view.php?id="]').forEach(function (link) {
      var href = link.getAttribute('href') || '';
      var match = href.match(/[?&]id=(\d+)/);
      if (!match) return;
      var id = Number(match[1]);
      var title = (link.textContent || '').toLowerCase().trim();
      if (!id || !title || title === 'course' || title === 'detail') return;
      var original = (link.getAttribute('data-course-name') || link.textContent || '').trim();
      if (!byId.has(id)) byId.set(id, { id: id, title: original });
    });
    return Array.from(byId.values());
  }

  function sleep(ms) {
    return new Promise(function (resolve) { setTimeout(resolve, ms); });
  }

  async function waitForRenderedCourses(timeoutMs) {
    var deadline = Date.now() + timeoutMs;
    while (Date.now() < deadline) {
      var courses = coursesFromDocument(document);
      if (courses.length) return courses;
      if (isLoginDocument(document, location.href)) throw authError();
      await sleep(250);
    }
    return [];
  }

  async function loadCoursesFromAjax() {
    var sesskey = window.M && window.M.cfg && window.M.cfg.sesskey;
    if (!sesskey) return [];
    var response = await fetch('/lib/ajax/service.php?sesskey=' + encodeURIComponent(sesskey) +
      '&info=core_course_get_enrolled_courses_by_timeline_classification', {
      method: 'POST',
      credentials: 'include',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify([{
        index: 0,
        methodname: 'core_course_get_enrolled_courses_by_timeline_classification',
        args: { classification: 'all', limit: 0, offset: 0, sort: 'fullname' },
      }]),
    });
    if (!response.ok) return [];
    var payload = await response.json();
    if (!Array.isArray(payload) || !payload.length) return [];
    var data = payload[0] && payload[0].data;
    var courses = (data && data.courses) ||
      (payload[0] && payload[0].courses) || [];
    if (!Array.isArray(courses)) return [];
    return courses.map(function (course) {
      return {
        id: Number(course.id),
        title: String(course.fullname || course.shortname || course.displayname || course.name || '').trim(),
      };
    }).filter(function (course) { return course.id && course.title; });
  }

  async function loadCourses() {
    var onCoursesPage = location.pathname === '/my/courses.php';
    if (!onCoursesPage) {
      var response = await fetch('/my/courses.php', { credentials: 'include', redirect: 'follow' });
      if (!response.ok) throw new Error('HTTP ' + response.status);
      var html = await response.text();
      var fetchedDoc = parseDocument(html);
      if (isLoginDocument(fetchedDoc, response.url || '/my/courses.php')) throw authError();
      var fetched = coursesFromDocument(fetchedDoc);
      if (fetched.length) return fetched;
    } else {
      if (isLoginDocument(document, location.href)) throw authError();
      var rendered = await waitForRenderedCourses(10000);
      if (rendered.length) return rendered;
    }
    return await loadCoursesFromAjax();
  }

  async function loadActionEvents() {
    var sesskey = window.M && window.M.cfg && window.M.cfg.sesskey;
    if (!sesskey) return [];
    var now = Math.floor(Date.now() / 1000);
    var from = now - 180 * 24 * 60 * 60;
    var to = now + 180 * 24 * 60 * 60;
    var body = JSON.stringify([{
      index: 0,
      methodname: 'core_calendar_get_action_events_by_timesort',
      args: {
        limitnum: 50,
        timesortfrom: from,
        timesortto: to,
        aftereventid: 0,
      },
    }]);
    var url = '/lib/ajax/service.php?sesskey=' + encodeURIComponent(sesskey) +
      '&info=core_calendar_get_action_events_by_timesort';
    var response = await fetch(url, {
      method: 'POST',
      credentials: 'include',
      headers: { 'Content-Type': 'application/json' },
      body: body,
    });
    if (!response.ok) return [];
    var payload = await response.json();
    if (!Array.isArray(payload) || !payload.length) return [];
    var entry = payload[0] || {};
    if (entry.error) return [];
    var data = entry.data || entry;
    var events = data.events || entry.events || [];
    if (!Array.isArray(events)) return [];
    var byId = new Map();
    events.forEach(function (ev) {
      if (!ev) return;
      var component = ev.component || ev.modname || ev.modulename || '';
      if (!component) return;
      if (component.indexOf('mod_') !== 0) component = 'mod_' + component;
      var eventtype = ev.eventtype || 'due';
      var timestart = Number(ev.timestart || ev.timesort || 0);
      if (timestart > 0 && timestart < 100000000000) timestart = timestart * 1000;
      if (!timestart) return;
      var id = String(ev.id || ev.eventid || '');
      if (!id || byId.has(id)) return;
      var course = ev.course || {};
      var action = ev.action || (ev.event && ev.event.action) || null;
      var submitted = null;
      var actionName = action && action.name ? String(action.name).toLowerCase() : '';
      if (/\badd submission\b/.test(actionName)) {
        submitted = false;
      } else if (/(edit|remove|resubmit) submission\b/.test(actionName)) {
        submitted = true;
      } else if (action && typeof action.actionable === 'boolean') {
        submitted = action.actionable === false;
      }
      byId.set(id, {
        id: id,
        title: String(ev.name || ev.title || 'Tugas'),
        timestart: timestart,
        url: ev.url || (action && action.url) || null,
        component: component,
        eventtype: eventtype,
        courseId: course.id || ev.courseid || ev.courseId || null,
        courseName: course.fullname || course.shortname || ev.coursename || null,
        submitted: submitted,
      });
    });
    return Array.from(byId.values());
  }

  function monthStarts() {
    var now = new Date();
    return [
      new Date(now.getFullYear(), now.getMonth(), 1),
      new Date(now.getFullYear(), now.getMonth() + 1, 1),
    ];
  }

  async function collectEventIds() {
    var ids = new Set();
    for (var i = 0; i < monthStarts().length; i++) {
      var time = Math.floor(monthStarts()[i].getTime() / 1000);
      try {
        var html = await fetchText('/calendar/view.php?view=month&time=' + time);
        var doc = parseDocument(html);
        doc.querySelectorAll('[data-event-id]').forEach(function (el) {
          var id = el.getAttribute('data-event-id');
          if (id) ids.add(String(id));
        });
      } catch (_) {
        // Calendar month may be unavailable; keep the other month's events.
      }
    }
    return Array.from(ids);
  }

  function eventFromResponse(entry) {
    if (!entry) return null;
    var data = entry.data ? entry.data : entry;
    if (data.event) return data.event;
    if (data.events && data.events.length) return data.events[0];
    return data;
  }

  async function loadDeadlines(eventIds) {
    var sesskey = window.M && window.M.cfg && window.M.cfg.sesskey;
    if (!sesskey) throw new Error('sesskey');
    var byId = new Map();
    for (var i = 0; i < eventIds.length; i++) {
      var id = eventIds[i];
      if (byId.has(id)) continue;
      var body = JSON.stringify([{
        index: 0,
        methodname: 'core_calendar_get_calendar_event_by_id',
        args: { eventid: String(id) },
      }]);
      var url = '/lib/ajax/service.php?sesskey=' + encodeURIComponent(sesskey) +
        '&info=core_calendar_get_calendar_event_by_id';
      var response = await fetch(url, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: body,
      });
      if (!response.ok) continue;
      var payload = await response.json();
      if (!Array.isArray(payload)) continue;
      for (var j = 0; j < payload.length; j++) {
        var ev = eventFromResponse(payload[j]);
        if (!ev) continue;
        var component = ev.component || ev.modname || '';
        var eventtype = ev.eventtype || '';
        var wanted = (component === 'mod_assign' && eventtype === 'due') ||
          (component === 'mod_quiz' && eventtype === 'close');
        if (!wanted) continue;
        var eventId = String(ev.id || id);
        if (byId.has(eventId)) continue;
        var timestart = Number(ev.timestart || 0);
        if (timestart > 0 && timestart < 100000000000) timestart = timestart * 1000;
        if (!timestart) continue;
        var course = ev.course || {};
        byId.set(eventId, {
          id: eventId,
          title: String(ev.name || ev.title || 'Tugas'),
          timestart: timestart,
          url: ev.url || (ev.action && ev.action.url) || null,
          component: component,
          eventtype: eventtype,
          courseId: course.id || ev.courseid || ev.courseId || null,
          courseName: course.fullname || course.shortname || ev.coursename || null,
        });
      }
    }
    return Array.from(byId.values());
  }

  function submissionStateFromDocument(doc) {
    if (!doc || !doc.querySelector) return null;
    var statusEl = doc.querySelector('.submissionstatustable, #submissionstatus');
    var statusText = statusEl ? (statusEl.textContent || '') : '';
    var buttons = Array.prototype.slice.call(
      doc.querySelectorAll('a, button, input[type="submit"], input[type="button"]')
    ).map(function (el) {
      return (el.textContent || el.value || '').trim().toLowerCase();
    }).filter(Boolean);
    var buttonHas = function (re) {
      return buttons.some(function (label) { return re.test(label); });
    };
    if (/submitted for grading/i.test(statusText) ||
      buttonHas(/^(edit|remove|resubmit) submission\b/) ||
      buttonHas(/^resubmit\b/)) {
      return true;
    }
    if (buttonHas(/^add submission\b/) ||
      /no submissions have been made yet|not submitted/i.test(statusText)) {
      return false;
    }
    return null;
  }

  async function enrichSubmissionStates(deadlines) {
    var targets = deadlines.filter(function (item) {
      return item.component === 'mod_assign' && item.url;
    });
    var index = 0;
    async function worker() {
      while (index < targets.length) {
        var item = targets[index++];
        try {
          var html = await fetchText(new URL(item.url, location.href).href);
          item.submitted = submissionStateFromDocument(parseDocument(html));
        } catch (_) {
          item.submitted = null;
        }
      }
    }
    var workers = [];
    for (var i = 0; i < Math.min(4, targets.length); i++) workers.push(worker());
    await Promise.all(workers);
    return deadlines;
  }

  async function run() {
    installPromptGuard();
    if (isLoginDocument(document, location.href)) {
      send('ILMU2_AUTH_REQUIRED', { message: 'Silakan login ke Ilmu2 terlebih dahulu.' });
      return;
    }
    try {
      var courses = await loadCourses();
      if (!courses.length) {
        send('ILMU2_EMPTY', { message: 'Course Ilmu2 belum ditemukan.' });
        return;
      }
      send('ILMU2_COURSES', { courses: courses });
      var deadlines = [];
      try {
        deadlines = await loadActionEvents();
      } catch (_) {
        deadlines = [];
      }
      if (!deadlines.length) {
        var eventIds = await collectEventIds();
        deadlines = await loadDeadlines(eventIds);
      }
      deadlines = await enrichSubmissionStates(deadlines);
      send('ILMU2_DEADLINES', { deadlines: deadlines });
    } catch (error) {
      if (error && error.code === 'AUTH_REQUIRED') {
        send('ILMU2_AUTH_REQUIRED', { message: 'Silakan login ke Ilmu2 terlebih dahulu.' });
      } else {
        send('SYNC_ERROR', { message: 'Sinkronisasi Ilmu2 gagal. Silakan coba lagi.' });
      }
    }
  }

  installPromptGuard();
  run();
})();
