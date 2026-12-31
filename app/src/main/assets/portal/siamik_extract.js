(function () {
  var bridge = window.EelmooBridge;

  function send(type, payload) {
    if (bridge && typeof bridge.onPayload === 'function') {
      bridge.onPayload(type, JSON.stringify(payload));
    }
  }

  function cellText(cell) {
    return (cell.innerText || cell.textContent || '').replace(/\s+/g, ' ').trim();
  }

  function parseKrs() {
    var rows = [];
    var tables = document.querySelectorAll('table');
    for (var t = 0; t < tables.length; t++) {
      var table = tables[t];
      var trs = table.querySelectorAll('tr');
      var mapping = null;
      for (var r = 0; r < trs.length; r++) {
        var cells = Array.from(trs[r].querySelectorAll('th,td'));
        if (!cells.length) continue;
        var values = cells.map(cellText);
        if (!mapping) {
          var lower = values.map(function (v) { return v.toLowerCase(); });
          var headerIndex = {};
          ['kode', 'nama', 'sks', 'kelas', 'ruang', 'tanggal'].forEach(function (key) {
            var index = lower.findIndex(function (v) {
              if (key === 'nama') return v.indexOf('nama') >= 0;
              return v.indexOf(key) >= 0;
            });
            if (index >= 0) headerIndex[key] = index;
          });
          if (headerIndex.kode !== undefined && headerIndex.nama !== undefined) {
            mapping = headerIndex;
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
        var kode = values[mapping.kode] || '';
        var nama = values[mapping.nama] || '';
        if (!nama) continue;
        var sksText = mapping.sks !== undefined ? values[mapping.sks] : '';
        var sks = sksText && /^\d+$/.test(sksText) ? Number(sksText) : null;
        rows.push({
          kode: kode || null,
          nama: nama,
          sks: sks,
          kelas: mapping.kelas !== undefined ? (values[mapping.kelas] || null) : null,
          ruang: mapping.ruang !== undefined ? (values[mapping.ruang] || null) : null,
          tanggal: mapping.tanggal !== undefined ? (values[mapping.tanggal] || null) : null,
        });
      }
    }
    return rows;
  }

  function parseProfile() {
    var pairs = {};
    document.querySelectorAll('tr').forEach(function (tr) {
      var cells = Array.from(tr.querySelectorAll('td,th')).map(cellText).filter(function (v) { return v; });
      if (cells.length >= 2) pairs[cells[0].toLowerCase()] = cells[1];
    });
    document.querySelectorAll('dt').forEach(function (dt) {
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

    var bodyLines = (document.body && document.body.innerText ? document.body.innerText : '')
      .split(/\r?\n/).map(function (line) { return line.replace(/\s+/g, ' ').trim(); }).filter(Boolean);

    function findLine(regex) {
      for (var i = 0; i < bodyLines.length; i++) {
        var match = bodyLines[i].match(regex);
        if (match && match[1]) return match[1].trim();
      }
      return '';
    }

    function valueAfterLabel(labels) {
      var nodes = document.querySelectorAll('span, label, dt, th, b, strong');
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
    var prodi = valueAfterLabel(['program studi', 'prodi']) || findPair('program studi') || findPair('prodi') || findLine(/^(?:Program Studi|Prodi)\s*[:=]\s*(.+)$/i);
    return { nama: nama, npm: npm, prodi: prodi };
  }

  try {
    if (location.pathname === '/html/siamik/cetakKRS.asp') {
      var rows = parseKrs();
      if (!rows.length) {
        send('SYNC_ERROR', { message: 'Data KRS SIAMIK tidak ditemukan.' });
      } else {
        send('SIAMIK_KRS', { rows: rows });
      }
    } else if (location.pathname === '/html/siamik/main2.asp') {
      if (!document.querySelector('a[href*="cetakKRS.asp"]')) {
        location.replace('https://siamik.upnjatim.ac.id/html/siamik/login2023.asp');
        return;
      }
      var profile = parseProfile();
      if (!profile.nama || !profile.npm || !profile.prodi) {
        send('SYNC_ERROR', { message: 'Profil SIAMIK tidak ditemukan.' });
      } else {
        send('SIAMIK_PROFILE', profile);
      }
      return;
    }
  } catch (_) {
    send('SYNC_ERROR', { message: 'Data SIAMIK gagal dibaca.' });
  }
})();
