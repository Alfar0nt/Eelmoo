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

  async function loadCourses() {
    var doc = document;
    if (location.pathname !== '/my/courses.php') {
      doc = parseDocument(await fetchText('/my/courses.php'));
    }
    var byId = new Map();
    doc.querySelectorAll('a[href*="/course/view.php?id="]').forEach(function (link) {
      var href = link.getAttribute('href') || '';
      var match = href.match(/[?&]id=(\d+)/);
      if (!match) return;
      var id = Number(match[1]);
      var title = (link.textContent || '').trim();
      if (!id || !title) return;
      if (!byId.has(id)) byId.set(id, { id: id, title: title });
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

  async function run() {
    installPromptGuard();
    try {
      var courses = await loadCourses();
      send('ILMU2_COURSES', { courses: courses });
      var eventIds = await collectEventIds();
      var deadlines = await loadDeadlines(eventIds);
      send('ILMU2_DEADLINES', { deadlines: deadlines });
    } catch (_) {
      send('SYNC_ERROR', { message: 'Sinkronisasi Ilmu2 gagal. Silakan coba lagi.' });
    }
  }

  installPromptGuard();
  run();
})();
