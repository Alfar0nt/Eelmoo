(function () {
  var bridge = window.EelmooBridge;
  var BASE = '/html/siamik/';

  if (!window.__eelmooSiamikSync) return;
  window.__eelmooSiamikSync = false;

  function send(type, payload) {
    if (bridge && typeof bridge.onPayload === 'function') {
      bridge.onPayload(type, JSON.stringify(payload));
    }
  }

  function cellText(cell) {
    return (cell.innerText || cell.textContent || '').replace(/\s+/g, ' ').trim();
  }

  function isLoginHtml(html, url) {
    if (url && /\/html\/siamik\/login2023\.asp(?:$|\?)/i.test(String(url))) return true;
    var text = String(html || '');
    if (/name\s*=\s*["']?npm["']?/i.test(text) && /name\s*=\s*["']?pass["']?/i.test(text)) return true;
    if (/name\s*=\s*["']?cap["']?/i.test(text) && /masuk2023\.asp/i.test(text)) return true;
    if (/<title[^>]*>\s*SIAMIK\s*Login\s*<\/title>/i.test(text)) return true;
    return false;
  }

  function parseDocument(html) {
    return new DOMParser().parseFromString(html, 'text/html');
  }

  function num(value) {
    if (value === null || value === undefined) return null;
    var match = String(value).replace(',', '.').match(/[-+]?\d+(?:\.\d+)?/);
    if (!match) return null;
    var number = Number(match[0]);
    return Number.isFinite(number) ? number : null;
  }

  function percent(value) {
    if (value === null || value === undefined) return null;
    var match = String(value).replace(',', '.').match(/(\d+(?:\.\d+)?)\s*%/);
    if (match) return Number(match[1]);
    var number = num(value);
    return number === null ? null : number;
  }

  function headerLower(cells) {
    return cells.map(function (v) { return v.toLowerCase(); });
  }

  function findColumn(lower, needles) {
    for (var n = 0; n < needles.length; n++) {
      var needle = needles[n];
      for (var i = 0; i < lower.length; i++) {
        if (lower[i].indexOf(needle) >= 0) return i;
      }
    }
    return -1;
  }

  function findRegexColumn(lower, regex) {
    for (var i = 0; i < lower.length; i++) {
      if (regex.test(lower[i])) return i;
    }
    return -1;
  }

  function parseKrs(doc) {
    var rows = [];
    var tables = doc.querySelectorAll('table');
    for (var t = 0; t < tables.length; t++) {
      var trs = tables[t].querySelectorAll('tr');
      var mapping = null;
      for (var r = 0; r < trs.length; r++) {
        var cells = Array.from(trs[r].querySelectorAll('th,td'));
        if (!cells.length) continue;
        var values = cells.map(cellText);
        if (!mapping) {
          var lower = headerLower(values);
          var kode = findColumn(lower, ['kode']);
          var nama = findColumn(lower, ['nama kuliah', 'nama mata kuliah', 'mata kuliah', 'nama mk', 'nama']);
          if (kode >= 0 && nama >= 0) {
            mapping = {
              kode: kode,
              nama: nama,
              sks: findColumn(lower, ['sks']),
              kelas: findColumn(lower, ['kelas']),
              ruang: findColumn(lower, ['ruang']),
              tanggal: findColumn(lower, ['tanggal']),
            };
            continue;
          }
        }
        if (!mapping) {
          var codeIndex = values.findIndex(function (v) { return /^[A-Za-z]{2,}\d{4,}$/.test(v); });
          if (codeIndex < 0) continue;
          mapping = {
            kode: codeIndex,
            nama: codeIndex + 1,
            sks: codeIndex + 2,
            kelas: codeIndex + 3,
            ruang: codeIndex + 4,
            tanggal: codeIndex + 5,
          };
        }
        var kodeValue = mapping.kode >= 0 ? (values[mapping.kode] || '') : '';
        var namaValue = mapping.nama >= 0 ? (values[mapping.nama] || '') : '';
        if (!namaValue) continue;
        if (/^(total|jumlah)\b/i.test(namaValue)) continue;
        var sksValue = mapping.sks >= 0 ? num(values[mapping.sks]) : null;
        rows.push({
          kode: kodeValue || null,
          nama: namaValue,
          sks: sksValue !== null ? Math.round(sksValue) : null,
          kelas: mapping.kelas >= 0 ? (values[mapping.kelas] || null) : null,
          ruang: mapping.ruang >= 0 ? (values[mapping.ruang] || null) : null,
          tanggal: mapping.tanggal >= 0 ? (values[mapping.tanggal] || null) : null,
        });
      }
    }
    return rows;
  }

  function parseProfile(doc, pageUrl) {
    var pairs = {};
    doc.querySelectorAll('tr').forEach(function (tr) {
      var cells = Array.from(tr.querySelectorAll('td,th')).map(cellText).filter(function (v) { return v; });
      if (cells.length >= 2) pairs[cells[0].toLowerCase()] = cells[1];
    });
    doc.querySelectorAll('dt').forEach(function (dt) {
      var dd = dt.nextElementSibling;
      if (!dd) return;
      var key = cellText(dt).toLowerCase();
      var value = cellText(dd);
      if (key && value) pairs[key] = value;
    });

    function findPair(part, exclude) {
      var keys = Object.keys(pairs);
      for (var i = 0; i < keys.length; i++) {
        var key = keys[i];
        if (key.indexOf(part) < 0) continue;
        if (exclude && key.indexOf(exclude) >= 0) continue;
        if (pairs[key]) return pairs[key];
      }
      return '';
    }

    var body = doc.body ? (doc.body.innerText || doc.body.textContent || '') : '';
    var bodyLines = body.split(/\r?\n/).map(function (line) {
      return line.replace(/\s+/g, ' ').trim();
    }).filter(Boolean);

    function findLine(regex) {
      for (var i = 0; i < bodyLines.length; i++) {
        var match = bodyLines[i].match(regex);
        if (match && match[1]) return match[1].trim();
      }
      return '';
    }

    function valueAfterLabel(labels) {
      var nodes = doc.querySelectorAll('span, label, dt, th, b, strong');
      for (var i = 0; i < nodes.length; i++) {
        var key = cellText(nodes[i]).replace(/:$/, '').toLowerCase();
        if (labels.indexOf(key) < 0) continue;
        var next = nodes[i].nextElementSibling;
        while (next) {
          var value = cellText(next);
          if (value) return value;
          next = next.nextElementSibling;
        }
      }
      return '';
    }

    var nama = valueAfterLabel(['nama']) || findPair('nama', 'program') || findLine(/^Nama\s*[:=]\s*(.+)$/i);
    var npm = valueAfterLabel(['npm']) || findPair('npm') || findLine(/^NPM\s*[:=]\s*([0-9]+)$/i);
    var prodi = valueAfterLabel(['program studi', 'prodi']) || findPair('program studi') ||
      findPair('prodi') || findLine(/^(?:Program Studi|Prodi)\s*[:=]\s*(.+)$/i);
    if (!nama || !npm || !prodi) return null;
    var semesterRaw = valueAfterLabel(['semester', 'semester aktif']) ||
      findPair('semester aktif') || findPair('semester') ||
      findLine(/^(?:Semester(?:\s+Aktif)?)\s*[:=]\s*(.+)$/i);
    var semesterMatch = String(semesterRaw || '').match(/\d+/);
    var profile = { nama: nama, npm: npm, prodi: prodi };
    if (semesterMatch) profile.semester = Number(semesterMatch[0]);
    return profile;
  }

  function parsePresensi(doc) {
    var rows = [];
    var tables = doc.querySelectorAll('table');
    for (var t = 0; t < tables.length; t++) {
      var trs = tables[t].querySelectorAll('tr');
      var mapping = null;
      for (var r = 0; r < trs.length; r++) {
        var cells = Array.from(trs[r].querySelectorAll('th,td'));
        if (!cells.length) continue;
        var values = cells.map(cellText);
        if (!mapping) {
          var lower = headerLower(values);
          var kode = findColumn(lower, ['kode']);
          var nama = findColumn(lower, ['nama mata kuliah', 'mata kuliah', 'nama mk', 'nama kuliah', 'nama']);
          if (kode >= 0 && nama >= 0) {
            mapping = {
              kode: kode,
              nama: nama,
              sks: findColumn(lower, ['sks']),
              kelas: findColumn(lower, ['kelas']),
              hadir: findColumn(lower, ['persentase', 'prosentase', 'persen', 'kehadiran', '%']),
              hadirCount: findColumn(lower, ['hadir']),
            };
            continue;
          }
        }
        if (!mapping) continue;
        var kodeValue = values[mapping.kode] || '';
        var namaValue = values[mapping.nama] || '';
        if (!namaValue) continue;
        if (/^(total|jumlah|rata-rata)\b/i.test(namaValue)) continue;
        var hadirValue = null;
        if (mapping.hadir >= 0) hadirValue = values[mapping.hadir] || null;
        if (!hadirValue && mapping.hadirCount >= 0) hadirValue = values[mapping.hadirCount] || null;
        var percentage = percent(hadirValue);
        rows.push({
          kode: kodeValue || null,
          nama: namaValue,
          sks: mapping.sks >= 0 ? num(values[mapping.sks]) : null,
          kelas: mapping.kelas >= 0 ? (values[mapping.kelas] || null) : null,
          kehadiran: hadirValue,
          persentase: percentage,
        });
      }
    }
    return rows;
  }

  function semesterNearTable(table) {
    var node = table.previousElementSibling;
    for (var i = 0; node && i < 4; i++, node = node.previousElementSibling) {
      var text = cellText(node);
      var match = text.match(/semester\s*[:=]?\s*([0-9]+)/i);
      if (match) return match[1];
    }
    var caption = table.querySelector('caption');
    if (caption) {
      var captionMatch = cellText(caption).match(/semester\s*[:=]?\s*([0-9]+)/i);
      if (captionMatch) return captionMatch[1];
    }
    return '';
  }

  function parseTranscript(doc) {
    var rows = [];
    var tables = doc.querySelectorAll('table');
    for (var t = 0; t < tables.length; t++) {
      var table = tables[t];
      var trs = table.querySelectorAll('tr');
      var mapping = null;
      var currentSemester = semesterNearTable(table);
      for (var r = 0; r < trs.length; r++) {
        var cells = Array.from(trs[r].querySelectorAll('th,td'));
        if (!cells.length) continue;
        var values = cells.map(cellText);
        if (values.length === 1 || (values.length === 2 && !values[1])) {
          var section = values[0].match(/semester\s*[:=]?\s*([0-9]+)/i);
          if (section) {
            currentSemester = section[1];
            continue;
          }
        }
        if (!mapping) {
          var lower = headerLower(values);
          var kode = findColumn(lower, ['kode']);
          var nama = findColumn(lower, ['nama mata kuliah', 'mata kuliah', 'nama mk', 'nama kuliah', 'nama']);
          if (kode >= 0 && nama >= 0) {
            mapping = {
              kode: kode,
              nama: nama,
              sks: findColumn(lower, ['sks']),
              grade: findColumn(lower, ['nilai', 'grade', 'huruf']),
              semester: findColumn(lower, ['semester', 'sem']),
              credit: findColumn(lower, ['kredit', 'bobot']),
              weighted: findRegexColumn(lower, /\bn\s*[x×*]\s*k\b|\bnxk\b/),
              note: findColumn(lower, ['keterangan', 'ket', 'note']),
            };
            continue;
          }
        }
        if (!mapping) continue;
        var kodeValue = values[mapping.kode] || '';
        var namaValue = values[mapping.nama] || '';
        if (!namaValue) continue;
        if (/^(total|jumlah|ipk|ips|indeks)\b/i.test(namaValue)) continue;
        var gradeValue = mapping.grade >= 0 ? (values[mapping.grade] || null) : null;
        var sksValue = mapping.sks >= 0 ? num(values[mapping.sks]) : null;
        if (!gradeValue && sksValue === null) continue;
        var semesterValue = mapping.semester >= 0 ? (values[mapping.semester] || '').trim() : '';
        rows.push({
          semester: semesterValue || currentSemester || '-',
          kode: kodeValue || null,
          nama: namaValue,
          sks: sksValue,
          nilai: gradeValue,
          kredit: mapping.credit >= 0 ? num(values[mapping.credit]) : null,
          nTimesK: mapping.weighted >= 0 ? num(values[mapping.weighted]) : null,
          keterangan: mapping.note >= 0 ? (values[mapping.note] || null) : null,
        });
      }
    }
    return rows;
  }

  async function fetchPage(path) {
    var response = await fetch(path, { credentials: 'include', redirect: 'follow' });
    if (!response.ok) throw new Error('HTTP ' + response.status);
    var html = await response.text();
    if (isLoginHtml(html, response.url || path)) {
      var auth = new Error('AUTH_REQUIRED');
      auth.code = 'AUTH_REQUIRED';
      throw auth;
    }
    return html;
  }

  async function optionalPage(path) {
    try {
      return parseDocument(await fetchPage(path));
    } catch (error) {
      if (error && error.code === 'AUTH_REQUIRED') throw error;
      return null;
    }
  }

  function dumpText() {
    return (document.body && (document.body.innerText || document.body.textContent)) || '';
  }

  async function run() {
    try {
      if (isLoginHtml(document.documentElement ? document.documentElement.outerHTML : dumpText(), location.href)) {
        send('SIAMIK_AUTH_REQUIRED', { message: 'Silakan login ke SIAMIK terlebih dahulu.' });
        return;
      }
      var profile = parseProfile(document, location.href);
      var krsDoc = await optionalPage(BASE + 'cetakKRS.asp');
      var presensiDoc = await optionalPage(BASE + 'presensiKuliah.asp');
      var transkripDoc = await optionalPage(BASE + 'transkripPertor6.asp');
      send('SIAMIK_SYNC', {
        profile: profile,
        krs: krsDoc ? parseKrs(krsDoc) : null,
        presensi: presensiDoc ? parsePresensi(presensiDoc) : null,
        transkrip: transkripDoc ? parseTranscript(transkripDoc) : null,
      });
    } catch (error) {
      if (error && error.code === 'AUTH_REQUIRED') {
        send('SIAMIK_AUTH_REQUIRED', { message: 'Silakan login ke SIAMIK terlebih dahulu.' });
      } else {
        send('SYNC_ERROR', { message: 'Data SIAMIK gagal dibaca.' });
      }
    }
  }

  window.__eelmooSiamikExtractTest = { isLoginHtml: isLoginHtml };
  run();
})();