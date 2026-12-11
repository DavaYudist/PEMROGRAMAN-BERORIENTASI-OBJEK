/* Sistem Manajemen Rental · antarmuka web
   Semua aturan bisnis ada di Java (SistemRental). Berkas ini hanya menampilkan data
   dan mengirim aksi ke /api/<aksi>. Perkiraan tagihan di layar mengikuti aturan yang sama,
   tetapi angka yang tersimpan selalu hasil hitungan server. */

(function () {
  'use strict';

  var S = null;                     // state dari server
  var halaman = location.hash.replace('#', '') || 'ringkasan';
  var filterKontrak = 'aktif';
  var pelangganTerpilih = null;
  var cariPelanggan = '';

  var HARI = ['Minggu', 'Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu'];
  var BULAN = ['Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni', 'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'];

  // ------------------------------------------------------------------
  // Utilitas
  // ------------------------------------------------------------------
  function $(sel, root) { return (root || document).querySelector(sel); }
  function $$(sel, root) { return Array.prototype.slice.call((root || document).querySelectorAll(sel)); }

  function esc(s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }

  function ribuan(n) {
    var s = Math.round(Math.abs(n)).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    return (n < 0 ? '-' : '') + s;
  }
  function rp(n) { return 'Rp ' + ribuan(n || 0); }

  function tgl(iso) { return iso ? new Date(iso) : null; }
  function dua(n) { return (n < 10 ? '0' : '') + n; }
  function jam(iso) { var d = tgl(iso); return d ? dua(d.getHours()) + '.' + dua(d.getMinutes()) : '-'; }
  function tanggalPendek(iso) { var d = tgl(iso); return d ? d.getDate() + ' ' + BULAN[d.getMonth()].slice(0, 3) : '-'; }
  function waktu(iso) { return iso ? tanggalPendek(iso) + ', ' + jam(iso) : '-'; }
  function tanggalPanjang(iso) {
    var d = tgl(iso);
    return HARI[d.getDay()] + ', ' + d.getDate() + ' ' + BULAN[d.getMonth()] + ' ' + d.getFullYear();
  }
  function samaHari(a, b) {
    var x = tgl(a), y = tgl(b);
    return x && y && x.getFullYear() === y.getFullYear() && x.getMonth() === y.getMonth() && x.getDate() === y.getDate();
  }
  function keInputWaktu(d) {
    return d.getFullYear() + '-' + dua(d.getMonth() + 1) + '-' + dua(d.getDate()) + 'T' + dua(d.getHours()) + ':' + dua(d.getMinutes());
  }
  function lamaMenit(m) {
    if (m < 60) return m + ' mnt';
    var j = Math.floor(m / 60);
    return j + ' jam' + (m % 60 ? ' ' + (m % 60) + ' mnt' : '');
  }

  function ic(nama) { return '<svg class="ic"><use href="#i-' + nama + '"/></svg>'; }
  function plat(p, extra) { return '<span class="plate' + (extra ? ' ' + extra : '') + '">' + esc(p) + '</span>'; }
  function status(teks, jenis) { return '<span class="status status--' + jenis + '"><span class="dot"></span>' + esc(teks) + '</span>'; }

  function risiko(skor) {
    var cls = skor >= 60 ? ' is-high' : skor >= 35 ? ' is-mid' : '';
    return '<div class="risk' + cls + '" title="Skor risiko ' + skor + ' dari 100"><div class="risk-bar"><span style="width:' +
      Math.max(4, skor) + '%"></span></div><span class="risk-num">' + skor + '</span></div>';
  }

  function cariKendaraan(p) { return S.armada.filter(function (k) { return k.plat === p; })[0]; }
  function cariPelangganId(id) { return S.pelanggan.filter(function (p) { return p.id === id; })[0]; }
  function cariKontrak(id) { return S.kontrak.filter(function (k) { return k.id === id; })[0]; }

  // ------------------------------------------------------------------
  // Komunikasi dengan server
  // ------------------------------------------------------------------
  function minta(metode, url, body) {
    return new Promise(function (resolve, reject) {
      var x = new XMLHttpRequest();
      x.open(metode, url, true);
      x.setRequestHeader('Content-Type', 'application/x-www-form-urlencoded');
      x.onload = function () {
        try { resolve(JSON.parse(x.responseText)); } catch (e) { reject(new Error('Balasan server tidak terbaca')); }
      };
      x.onerror = function () { reject(new Error('Server tidak menjawab')); };
      x.send(body || null);
    });
  }

  function form(data) {
    return Object.keys(data).map(function (k) {
      return encodeURIComponent(k) + '=' + encodeURIComponent(data[k] == null ? '' : data[k]);
    }).join('&');
  }

  function aksi(nama, data, opsi) {
    opsi = opsi || {};
    return minta('POST', '/api/' + nama, form(data || {})).then(function (r) {
      S = r.state;
      toast(r.pesan, !r.ok);
      if (r.ok && opsi.tutup !== false) tutupModal();
      render();
      return r;
    }).catch(function (e) { toast(e.message, true); });
  }

  function muatState() {
    return minta('GET', '/api/state').then(function (r) { S = r; render(); })
      .catch(function () {
        $('#main').innerHTML = '<div class="page"><div class="card empty">Server sistem rental belum berjalan. Jalankan run.ps1 lalu buka lagi halaman ini.</div></div>';
      });
  }

  // ------------------------------------------------------------------
  // Toast & modal
  // ------------------------------------------------------------------
  var toastTimer;
  function toast(pesan, gagal) {
    if (!pesan) return;
    var t = $('#toast');
    t.textContent = pesan;
    t.className = 'toast is-show' + (gagal ? ' is-error' : '');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { t.className = 'toast' + (gagal ? ' is-error' : ''); }, gagal ? 5200 : 3200);
  }

  function bukaModal(judul, html, lebar) {
    $('#modalTitle').textContent = judul;
    $('#modalBody').innerHTML = html;
    $('.modal').className = 'modal' + (lebar ? ' is-wide' : '');
    $('#modal').hidden = false;
    var f = $('#modalBody input:not([type=hidden]), #modalBody select, #modalBody textarea');
    if (f) f.focus();
  }
  function tutupModal() { $('#modal').hidden = true; $('#modalBody').innerHTML = ''; }

  // ------------------------------------------------------------------
  // Render utama
  // ------------------------------------------------------------------
  var HALAMAN = {};

  function render() {
    if (!S) return;
    $('#namaUsaha').textContent = S.namaUsaha;
    document.title = S.namaUsaha + ' · Sistem Manajemen Rental';
    $$('.nav-item').forEach(function (b) { b.classList.toggle('is-active', b.dataset.page === halaman); });

    var cT = $('#cTamu');
    cT.textContent = S.ringkasan.tamuMenunggu || '';
    var cK = $('#cKontrak');
    cK.textContent = S.ringkasan.terlambat ? S.ringkasan.terlambat + ' telat' : '';
    cK.classList.toggle('is-alert', S.ringkasan.terlambat > 0);

    var ss = $('#saveState');
    ss.classList.toggle('is-dirty', S.belumDisimpan);
    ss.lastElementChild.textContent = S.belumDisimpan ? 'Ada perubahan belum disimpan' : 'Semua perubahan tersimpan';

    var fn = HALAMAN[halaman] || HALAMAN.ringkasan;
    $('#main').innerHTML = '<div class="page">' + fn() + '</div>';
  }

  function kepala(judul, sub, tombol) {
    return '<header class="page-head"><div><h1>' + esc(judul) + '</h1>' + (sub ? '<p>' + sub + '</p>' : '') +
      '</div><div class="page-actions">' + (tombol || '') + '</div></header>';
  }

  function stat(label, nilai, satuan, catatan, cls) {
    return '<div class="card stat' + (cls ? ' ' + cls : '') + '"><div class="stat-label">' + esc(label) + '</div>' +
      '<div class="stat-value">' + nilai + (satuan ? '<small>' + esc(satuan) + '</small>' : '') + '</div>' +
      '<div class="stat-note">' + catatan + '</div></div>';
  }

  // ------------------------------------------------------------------
  // Ringkasan
  // ------------------------------------------------------------------
  HALAMAN.ringkasan = function () {
    var r = S.ringkasan;
    var berjalan = S.kontrak.filter(function (k) { return k.status === 'BERJALAN'; }).length;

    var agenda = [];
    S.kontrak.forEach(function (k) {
      if (k.terlambat) agenda.push({ urut: 0, w: k.selesai, k: k, jenis: 'telat' });
      else if (k.status === 'DIPESAN' && samaHari(k.mulai, S.sekarang)) agenda.push({ urut: 1, w: k.mulai, k: k, jenis: 'keluar' });
      else if (k.status === 'BERJALAN' && samaHari(k.selesai, S.sekarang)) agenda.push({ urut: 1, w: k.selesai, k: k, jenis: 'kembali' });
    });
    agenda.sort(function (a, b) { return a.urut - b.urut || (a.w < b.w ? -1 : 1); });

    var agendaHtml = agenda.length ? agenda.map(function (a) {
      var k = a.k, judul, tombol;
      if (a.jenis === 'telat') {
        judul = 'Terlambat ' + k.jamTelat + ' jam · ' + esc(k.pelanggan);
        tombol = '<button class="btn btn--secondary btn--sm" data-act="kembali" data-id="' + k.id + '">' + ic('kembali') + 'Terima kembali</button>';
      } else if (a.jenis === 'keluar') {
        judul = 'Serahkan ke ' + esc(k.pelanggan);
        tombol = '<button class="btn btn--primary btn--sm" data-act="serah" data-id="' + k.id + '">' + ic('kunci') + 'Serahkan kunci</button>';
      } else {
        judul = 'Kembali dari ' + esc(k.pelanggan);
        tombol = '<button class="btn btn--secondary btn--sm" data-act="kembali" data-id="' + k.id + '">' + ic('kembali') + 'Terima kembali</button>';
      }
      return '<div class="list-row' + (a.jenis === 'telat' ? ' is-late' : '') + '"><span class="list-time">' + jam(a.w) + '</span>' +
        plat(k.plat) + '<div class="list-body"><div class="list-title">' + judul + '</div><div class="list-meta">' +
        esc(k.merk) + ' · ' + esc(k.tujuan) + (k.sopir ? ' · dengan sopir' : '') + '</div></div>' + tombol + '</div>';
    }).join('') : '<div class="empty">Tidak ada unit yang keluar atau kembali hari ini</div>';

    var antrean = S.tamu.filter(function (t) { return t.status !== 'SELESAI'; })
      .sort(function (a, b) { return a.datang < b.datang ? -1 : 1; });
    var antreanHtml = antrean.length ? antrean.map(function (t) {
      return '<div class="list-row"><span class="list-time">' + jam(t.datang) + '</span><div class="list-body"><div class="list-title">' +
        esc(t.nama) + '</div><div class="list-meta">' + esc(t.labelKeperluan) + ' · ' +
        (t.status === 'DILAYANI' ? 'sedang dilayani' : 'menunggu ' + lamaMenit(t.menitTunggu)) + '</div></div>' +
        (t.status === 'DILAYANI' ? status('Dilayani', 'accent') : status('Menunggu', t.menitTunggu >= 15 ? 'warn' : 'idle')) + '</div>';
    }).join('') : '<div class="empty">Tidak ada tamu menunggu</div>';

    return kepala(tanggalPanjang(S.sekarang), esc(S.namaUsaha) + ' · pukul ' + jam(S.sekarang),
        '<button class="btn btn--secondary" data-go="tamu">' + ic('tamu') + 'Catat tamu</button>' +
        '<button class="btn btn--primary" data-act="kontrak-baru">' + ic('plus') + 'Kontrak baru</button>') +
      '<div class="stats">' +
        stat('Unit siap jalan', r.tersedia, 'dari ' + r.total, r.disewa + ' disewa · ' + r.perawatan + ' perawatan', 'is-accent') +
        stat('Tamu menunggu', r.tamuMenunggu, 'orang', r.tamuHariIni + ' tamu datang hari ini') +
        stat('Jadwal hari ini', r.keluarHariIni + r.kembaliHariIni, 'unit', r.keluarHariIni + ' keluar · ' + r.kembaliHariIni + ' kembali') +
        stat('Terlambat kembali', r.terlambat, 'unit', 'dari ' + berjalan + ' kontrak berjalan', r.terlambat ? 'is-bad' : '') +
      '</div>' +
      '<div class="grid-main section">' +
        '<div><div class="section-head"><h2>Agenda hari ini</h2><span class="muted">Terlambat di urutan teratas</span></div><div class="card list">' + agendaHtml + '</div></div>' +
        '<div><div class="section-head"><h2>Antrean meja depan</h2><button class="btn btn--ghost btn--sm" data-go="tamu">Buka</button></div><div class="card list">' + antreanHtml + '</div></div>' +
      '</div>' +
      '<div class="section"><div class="section-head"><h2>Denah parkir</h2><button class="btn btn--ghost btn--sm" data-go="parkir">Buka denah</button></div>' +
        '<div class="card card-pad">' + denah(true) + '</div></div>';
  };

  // ------------------------------------------------------------------
  // Meja depan
  // ------------------------------------------------------------------
  var KEPERLUAN = [
    ['BOOKING', 'Booking unit'], ['TANYA_HARGA', 'Tanya harga'], ['AMBIL_UNIT', 'Ambil unit'],
    ['KEMBALIKAN_UNIT', 'Kembalikan unit'], ['SURVEI_DOKUMEN', 'Serahkan dokumen'], ['KOMPLAIN', 'Komplain']
  ];

  HALAMAN.tamu = function () {
    var aktif = S.tamu.filter(function (t) { return t.status !== 'SELESAI'; })
      .sort(function (a, b) { return a.datang < b.datang ? -1 : 1; });
    var selesai = S.tamu.filter(function (t) { return t.status === 'SELESAI' && samaHari(t.datang, S.sekarang); });

    var baris = aktif.map(function (t, i) {
      var aksiHtml = t.status === 'MENUNGGU'
        ? '<button class="btn btn--primary btn--sm" data-act="tamu-layani" data-id="' + t.id + '">Layani</button>'
        : ((t.keperluan === 'BOOKING' || t.keperluan === 'SURVEI_DOKUMEN')
            ? '<button class="btn btn--ghost btn--sm" data-act="daftar-dari-tamu" data-id="' + t.id + '">' + ic('pelanggan') + 'Daftarkan</button>' : '') +
          '<button class="btn btn--secondary btn--sm" data-act="tamu-selesai" data-id="' + t.id + '">' + ic('cek') + 'Selesai</button>';
      return '<tr><td class="num muted">' + (i + 1) + '</td><td><div class="cell-main">' + esc(t.nama) + '</div><div class="cell-sub mono">' + esc(t.hp || '-') + '</div></td>' +
        '<td>' + esc(t.labelKeperluan) + '</td><td>' + (t.plat !== '-' ? plat(t.plat, 'plate--tamu') : '<span class="muted">-</span>') + '</td>' +
        '<td><div class="num">' + jam(t.datang) + '</div><div class="cell-sub num' + (t.status === 'MENUNGGU' && t.menitTunggu >= 15 ? ' status--warn' : '') + '">' + (t.status === 'MENUNGGU' ? 'tunggu ' : 'ditunggu ') + lamaMenit(t.menitTunggu) + '</div></td>' +
        '<td>' + (t.status === 'DILAYANI' ? status('Dilayani', 'accent') : status('Menunggu', 'idle')) + '</td>' +
        '<td><div class="row-actions">' + aksiHtml + '</div></td></tr>';
    }).join('');

    var barisSelesai = selesai.map(function (t) {
      return '<tr><td><div class="cell-main">' + esc(t.nama) + '</div></td><td>' + esc(t.labelKeperluan) + '</td>' +
        '<td class="num">' + jam(t.datang) + ' – ' + jam(t.selesai) + '</td><td class="secondary">' + esc(t.catatan || '-') + '</td></tr>';
    }).join('');

    var opsi = KEPERLUAN.map(function (k) { return '<option value="' + k[0] + '">' + k[1] + '</option>'; }).join('');

    return kepala('Meja depan', 'Catat setiap orang yang datang, lalu layani sesuai urutan') +
      '<div class="grid-form">' +
        '<div>' +
          '<div class="section-head"><h2>Antrean</h2><span class="muted">' + aktif.length + ' orang</span></div>' +
          '<div class="card table-wrap"><table><thead><tr><th>#</th><th>Tamu</th><th>Keperluan</th><th>Kendaraan</th><th>Datang</th><th>Status</th><th></th></tr></thead><tbody>' +
          (baris || '<tr><td colspan="7" class="empty">Tidak ada tamu menunggu</td></tr>') + '</tbody></table></div>' +
          '<div class="section"><div class="section-head"><h2>Selesai hari ini</h2><span class="muted">' + selesai.length + ' kunjungan</span></div>' +
          '<div class="card table-wrap"><table><thead><tr><th>Tamu</th><th>Keperluan</th><th>Jam</th><th>Catatan</th></tr></thead><tbody>' +
          (barisSelesai || '<tr><td colspan="4" class="empty">Belum ada kunjungan selesai</td></tr>') + '</tbody></table></div></div>' +
        '</div>' +
        '<form class="card card-pad form" data-form="tamu-catat">' +
          '<div class="section-head" style="margin:0"><h2>Catat kedatangan</h2></div>' +
          '<label class="field"><span>Nama</span><input class="input" name="nama" required autocomplete="off"></label>' +
          '<label class="field"><span>Nomor HP</span><input class="input mono" name="hp" inputmode="tel" placeholder="0812 3456 7890"></label>' +
          '<label class="field"><span>Keperluan</span><select class="input" name="keperluan">' + opsi + '</select></label>' +
          '<label class="field"><span>Plat kendaraan tamu</span><input class="input mono" name="plat" placeholder="Kosongkan bila datang tanpa kendaraan"><small>Diparkir otomatis di zona B</small></label>' +
          '<div class="form-foot"><button class="btn btn--primary" type="submit">' + ic('plus') + 'Masukkan antrean</button></div>' +
        '</form>' +
      '</div>';
  };

  // ------------------------------------------------------------------
  // Pelanggan
  // ------------------------------------------------------------------
  function kelayakan(p) {
    if (p.daftarHitam) return status('Daftar hitam', 'bad');
    if (p.bolehLepasKunci) return status('Boleh lepas kunci', 'good');
    if (p.bolehSopir) return status('Wajib dengan sopir', 'warn');
    return status('Dokumen kurang', 'idle');
  }

  function chipDok(label, ada) {
    return '<span class="chip ' + (ada ? 'is-yes' : 'is-no') + '">' + (ada ? ic('cek') : '') + label + '</span>';
  }

  HALAMAN.pelanggan = function () {
    var q = cariPelanggan.toLowerCase();
    var daftar = S.pelanggan.filter(function (p) {
      return !q || p.nama.toLowerCase().indexOf(q) >= 0 || p.nik.indexOf(q) >= 0 || (p.instansi || '').toLowerCase().indexOf(q) >= 0;
    });
    if (!pelangganTerpilih && S.pelanggan.length) pelangganTerpilih = S.pelanggan[0].id;

    var baris = daftar.map(function (p) {
      return '<tr class="is-click' + (p.id === pelangganTerpilih ? ' is-selected' : '') + '" data-act="pilih-pelanggan" data-id="' + p.id + '">' +
        '<td><div class="cell-main">' + esc(p.nama) + '</div><div class="cell-sub">' + esc(p.instansi || p.labelJenis) + ' · <span class="mono">' + p.id + '</span></div></td>' +
        '<td><div class="chips">' + chipDok('KTP', p.ktp) + chipDok('SIM A', p.simA) + chipDok('KK', p.kk) + chipDok('Survei', p.survei) + '</div></td>' +
        '<td>' + risiko(p.skor) + '</td><td>' + kelayakan(p) + '</td></tr>';
    }).join('');

    var p = cariPelangganId(pelangganTerpilih);
    var detail = p ? detailPelanggan(p) : '<div class="card empty">Pilih pelanggan</div>';

    return kepala('Pelanggan', S.pelanggan.length + ' penyewa terdaftar · skor ' + S.ringkasan.batasLepasKunci + ' ke atas wajib pakai sopir',
        '<button class="btn btn--primary" data-act="daftar-pelanggan">' + ic('plus') + 'Daftarkan pelanggan</button>') +
      '<div class="grid-main">' +
        '<div><div style="margin-bottom:12px; position:relative; max-width:360px">' +
          '<input class="input" id="cariPelanggan" placeholder="Cari nama, NIK, atau instansi" value="' + esc(cariPelanggan) + '" style="padding-left:36px">' +
          '<span style="position:absolute; left:12px; top:10px; color:var(--ink-3)">' + ic('cari') + '</span></div>' +
          '<div class="card table-wrap"><table><thead><tr><th>Penyewa</th><th>Dokumen</th><th>Skor risiko</th><th>Kelayakan</th></tr></thead><tbody>' +
          (baris || '<tr><td colspan="4" class="empty">Tidak ada yang cocok</td></tr>') + '</tbody></table></div></div>' +
        detail +
      '</div>';
  };

  function detailPelanggan(p) {
    var korporat = p.jenis === 'KORPORAT';
    var cek = function (nama, label, nilai) {
      return '<label class="check"><input type="checkbox" name="' + nama + '"' + (nilai ? ' checked' : '') + '>' + label + '</label>';
    };
    return '<aside class="card detail">' +
      '<div class="detail-head"><div><h3>' + esc(p.nama) + '</h3><div class="muted">' + esc(korporat ? 'Penanggung jawab · ' + p.instansi : 'Perorangan') + '</div></div>' + risiko(p.skor) + '</div>' +
      '<dl class="kv"><dt>NIK</dt><dd class="mono">' + esc(p.nik) + '</dd><dt>HP</dt><dd class="mono">' + esc(p.hp) + '</dd>' +
        '<dt>Alamat</dt><dd>' + esc(p.alamat) + '</dd><dt>Sewa selesai</dt><dd>' + p.sewaSelesai + ' kali</dd></dl>' +
      '<form data-form="pelanggan-dokumen" data-auto><input type="hidden" name="id" value="' + p.id + '"><div class="sub-title">Dokumen yang sudah diperiksa</div><div class="check-grid">' +
        cek('ktp', 'KTP asli', p.ktp) + cek('simA', 'SIM A', p.simA) + cek('kk', 'Kartu keluarga', p.kk) +
        cek('idKerja', 'ID kerja atau NPWP', p.idKerja) + cek('survei', korporat ? 'Survei kantor' : 'Survei rumah', p.survei) +
        (korporat ? cek('suratTugas', 'Surat tugas instansi', p.suratTugas) : '') +
      '</div></form>' +
      '<div><div class="sub-title">Catatan skor</div>' + (p.alasanRisiko.length
        ? '<ul class="reasons">' + p.alasanRisiko.map(function (a) { return '<li>' + esc(a) + '</li>'; }).join('') + '</ul>'
        : '<div class="muted" style="font-size:13px">Tidak ada catatan</div>') + '</div>' +
      (p.daftarHitam ? '<div class="hint is-bad">Daftar hitam: ' + esc(p.alasanHitam) + '</div>'
        : (!p.bolehLepasKunci ? '<div class="hint is-warn">' + esc(p.alasanTolak || 'Belum memenuhi syarat') + '</div>' : '')) +
      '<div class="page-actions">' +
        (!p.daftarHitam ? '<button class="btn btn--primary" data-act="kontrak-baru" data-pelanggan="' + p.id + '">' + ic('kontrak') + 'Buat kontrak</button>' : '') +
        (p.daftarHitam
          ? '<button class="btn btn--secondary" data-act="hitam-keluar" data-id="' + p.id + '">Keluarkan dari daftar hitam</button>'
          : '<button class="btn btn--danger" data-act="hitam-masuk" data-id="' + p.id + '">Masukkan daftar hitam</button>') +
      '</div></aside>';
  }

  function modalDaftarPelanggan(awal) {
    awal = awal || {};
    bukaModal('Daftarkan pelanggan',
      '<form class="form" data-form="pelanggan-daftar">' +
        '<div class="seg" role="radiogroup"><label><input type="radio" name="jenis" value="PERORANGAN" checked><span>Perorangan</span></label>' +
        '<label><input type="radio" name="jenis" value="KORPORAT"><span>Instansi atau perusahaan</span></label></div>' +
        '<label class="field" data-instansi hidden><span>Nama instansi</span><input class="input" name="instansi"></label>' +
        '<label class="field"><span data-label-nama>Nama sesuai KTP</span><input class="input" name="nama" required value="' + esc(awal.nama || '') + '"></label>' +
        '<div class="form-row"><label class="field"><span>NIK</span><input class="input mono" name="nik" inputmode="numeric" maxlength="16" required placeholder="16 digit"></label>' +
        '<label class="field"><span>Nomor HP</span><input class="input mono" name="hp" inputmode="tel" required value="' + esc(awal.hp || '') + '"></label></div>' +
        '<label class="field"><span>Alamat</span><input class="input" name="alamat" required></label>' +
        '<p class="muted" style="font-size:13px">Kelengkapan dokumen dicentang setelah pelanggan terdaftar, di panel pelanggan</p>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Daftarkan</button></div>' +
      '</form>');
  }

  // ------------------------------------------------------------------
  // Kontrak sewa
  // ------------------------------------------------------------------
  function statusKontrak(k) {
    if (k.terlambat) return status('Terlambat ' + k.jamTelat + ' jam', 'bad');
    if (k.status === 'BERJALAN') return status('Berjalan', 'accent');
    if (k.status === 'DIPESAN') return status('Dipesan', 'warn');
    if (k.status === 'SELESAI') return status('Selesai', 'good');
    return status('Dibatalkan', 'idle');
  }

  HALAMAN.kontrak = function () {
    var grup = {
      aktif: function (k) { return k.status === 'DIPESAN' || k.status === 'BERJALAN'; },
      terlambat: function (k) { return k.terlambat; },
      selesai: function (k) { return k.status === 'SELESAI'; },
      batal: function (k) { return k.status === 'DIBATALKAN'; },
      semua: function () { return true; }
    };
    var label = { aktif: 'Aktif', terlambat: 'Terlambat', selesai: 'Selesai', batal: 'Dibatalkan', semua: 'Semua' };
    var tabs = Object.keys(grup).map(function (g) {
      return '<button class="tab' + (g === filterKontrak ? ' is-active' : '') + '" data-act="filter-kontrak" data-id="' + g + '">' +
        label[g] + '<span class="num">' + S.kontrak.filter(grup[g]).length + '</span></button>';
    }).join('');

    var baris = S.kontrak.filter(grup[filterKontrak]).map(function (k) {
      var tombol = '';
      if (k.status === 'DIPESAN') {
        tombol = '<button class="btn btn--primary btn--sm" data-act="serah" data-id="' + k.id + '">' + ic('kunci') + 'Serahkan</button>' +
          '<button class="btn btn--ghost btn--sm" data-act="batal" data-id="' + k.id + '">Batalkan</button>';
      } else if (k.status === 'BERJALAN') {
        tombol = '<button class="btn btn--secondary btn--sm" data-act="kembali" data-id="' + k.id + '">' + ic('kembali') + 'Terima kembali</button>';
      }
      return '<tr><td><div class="cell-main mono">' + k.id + '</div><div class="cell-sub">dibuat ' + tanggalPendek(k.dibuat) + '</div></td>' +
        '<td><div class="cell-main">' + esc(k.pelanggan) + '</div><div class="cell-sub">' + esc(k.tujuan) + '</div></td>' +
        '<td>' + plat(k.plat) + '<div class="cell-sub" style="margin-top:4px">' + esc(k.merk) + '</div></td>' +
        '<td><div class="num">' + waktu(k.mulai) + '</div><div class="num cell-sub">' + waktu(k.selesai) + ' · ' + k.hari + ' hari</div></td>' +
        '<td>' + (k.sopir ? 'Dengan sopir' : 'Lepas kunci') + '<div class="cell-sub">' + esc(k.jaminan === '-' ? 'Tanpa jaminan' : k.jaminan) + '</div></td>' +
        '<td class="r"><div class="num">' + rp(k.total) + '</div><div class="num cell-sub">' + (k.status === 'SELESAI' ? 'lunas' : 'DP ' + rp(k.uangMuka)) + '</div></td>' +
        '<td>' + statusKontrak(k) + '</td><td><div class="row-actions">' + tombol + '</div></td></tr>';
    }).join('');

    return kepala('Kontrak sewa', 'Pesan unit, serahkan kunci, dan terima unit kembali dengan rincian tagihan',
        '<button class="btn btn--primary" data-act="kontrak-baru">' + ic('plus') + 'Kontrak baru</button>') +
      '<div class="tabs">' + tabs + '</div>' +
      '<div class="card table-wrap"><table><thead><tr><th>Kontrak</th><th>Penyewa</th><th>Unit</th><th>Ambil · kembali</th><th>Jenis</th><th class="r">Tagihan</th><th>Status</th><th></th></tr></thead><tbody>' +
      (baris || '<tr><td colspan="8" class="empty">Tidak ada kontrak di kelompok ini</td></tr>') + '</tbody></table></div>';
  };

  function modalKontrakBaru(idPelanggan, platAwal) {
    var mulai = new Date(tgl(S.sekarang).getTime() + 60 * 60000);
    mulai.setMinutes(0);
    var selesai = new Date(mulai.getTime() + 24 * 3600000);

    var opsiP = S.pelanggan.map(function (p) {
      var ket = p.daftarHitam ? ' · daftar hitam' : (!p.bolehLepasKunci ? ' · wajib sopir' : '');
      return '<option value="' + p.id + '"' + (p.id === idPelanggan ? ' selected' : '') + (p.daftarHitam ? ' disabled' : '') + '>' +
        esc(p.nama) + (p.instansi ? ' (' + esc(p.instansi) + ')' : '') + ket + '</option>';
    }).join('');
    var opsiK = S.armada.map(function (k) {
      return '<option value="' + esc(k.plat) + '"' + (k.plat === platAwal ? ' selected' : '') + (k.status === 'PERAWATAN' ? ' disabled' : '') + '>' +
        esc(k.plat) + ' · ' + esc(k.merk) + ' · ' + rp(k.tarifHarian) + '/hari' + (k.status !== 'TERSEDIA' ? ' · ' + k.labelStatus.toLowerCase() : '') + '</option>';
    }).join('');

    bukaModal('Kontrak baru',
      '<form class="form" data-form="kontrak-buat" data-hitung>' +
        '<label class="field"><span>Penyewa</span><select class="input" name="pelanggan" required><option value="">Pilih penyewa</option>' + opsiP + '</select></label>' +
        '<label class="field"><span>Unit</span><select class="input" name="plat" required><option value="">Pilih unit</option>' + opsiK + '</select></label>' +
        '<div class="form-row"><label class="field"><span>Ambil</span><input class="input mono" type="datetime-local" name="mulai" required value="' + keInputWaktu(mulai) + '"></label>' +
        '<label class="field"><span>Kembali</span><input class="input mono" type="datetime-local" name="selesai" required value="' + keInputWaktu(selesai) + '"></label></div>' +
        '<div class="seg" role="radiogroup"><label><input type="radio" name="sopir" value="false" checked><span>Lepas kunci</span></label>' +
        '<label><input type="radio" name="sopir" value="true"><span>Dengan sopir</span></label></div>' +
        '<label class="field"><span>Tujuan</span><input class="input" name="tujuan" required placeholder="Misalnya Pamekasan, acara keluarga"></label>' +
        '<div class="form-row"><label class="field"><span>Jaminan</span><input class="input" name="jaminan" placeholder="Motor, BPKB, atau uang jaminan"></label>' +
        '<label class="field"><span>Uang muka</span><input class="input mono" name="dp" inputmode="numeric" placeholder="0"></label></div>' +
        '<div data-estimasi></div>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Buat kontrak</button></div>' +
      '</form>');
    hitungKontrakBaru();
  }

  function hitungKontrakBaru() {
    var f = $('#modalBody form[data-hitung]');
    if (!f) return;
    var p = cariPelangganId(f.pelanggan.value), k = cariKendaraan(f.plat.value);
    var sopir = f.querySelector('input[name=sopir]:checked').value === 'true';
    var out = $('[data-estimasi]', f);
    var catatan = '';
    if (p && !sopir && !p.bolehLepasKunci) {
      catatan = '<div class="hint is-warn">' + esc(p.alasanTolak || 'Penyewa belum memenuhi syarat lepas kunci') + '. Pilih dengan sopir.</div>';
    }
    if (!k || !f.mulai.value || !f.selesai.value) { out.innerHTML = catatan; return; }
    var menit = (new Date(f.selesai.value) - new Date(f.mulai.value)) / 60000;
    if (menit <= 0) { out.innerHTML = catatan + '<div class="hint is-bad">Waktu kembali harus setelah waktu ambil</div>'; return; }
    var hari = Math.max(1, Math.ceil(menit / 1440));
    var tarif = k.tarifHarian + (sopir ? k.tarifSopir : 0);
    out.innerHTML = catatan + '<div class="bill"><div class="bill-row"><span>' + hari + ' hari × ' + rp(k.tarifHarian) + '</span><span class="num">' + rp(hari * k.tarifHarian) + '</span></div>' +
      (sopir ? '<div class="bill-row"><span>Sopir ' + hari + ' hari × ' + rp(k.tarifSopir) + '</span><span class="num">' + rp(hari * k.tarifSopir) + '</span></div>' : '') +
      '<div class="bill-row"><span>Telat 1–3 jam</span><span class="num">' + rp(k.dendaPerJam) + ' per jam</span></div>' +
      '<div class="bill-total"><span>Biaya sewa</span><strong>' + rp(hari * tarif) + '</strong></div></div>';
  }

  function modalSerah(id) {
    var k = cariKontrak(id), u = cariKendaraan(k.plat);
    bukaModal('Serahkan kunci · ' + k.id,
      '<form class="form" data-form="kontrak-serah"><input type="hidden" name="id" value="' + k.id + '">' +
        '<div style="display:flex; align-items:center; gap:12px">' + plat(k.plat, 'plate--lg') + '<div><div class="cell-main">' + esc(k.merk) + '</div><div class="cell-sub">ke ' + esc(k.pelanggan) + ' · ' + (k.sopir ? 'dengan sopir' : 'lepas kunci') + '</div></div></div>' +
        '<div class="form-row"><label class="field"><span>Odometer saat keluar</span><input class="input mono" name="odo" inputmode="numeric" required value="' + u.odometer + '"><small>Terakhir tercatat ' + ribuan(u.odometer) + ' km</small></label>' +
        '<label class="field"><span>BBM <b class="mono" data-bbm-teks>' + u.bbm + '%</b></span><input type="range" name="bbm" min="0" max="100" step="5" value="' + u.bbm + '" data-bbm></label></div>' +
        '<div class="check-grid"><label class="check"><input type="checkbox" name="stnk" checked>STNK ada di mobil</label><label class="check"><input type="checkbox" name="ban" checked>Ban serep dan dongkrak</label></div>' +
        '<label class="field"><span>Kondisi bodi dan interior</span><textarea class="input" name="catatan" placeholder="Catat baret atau penyok yang sudah ada, lalu foto keempat sisi mobil"></textarea></label>' +
        (!k.sopir ? '<div class="hint">BBM dikembalikan setara saat ambil. Kekurangan ditagih ' + rp(S.ringkasan.hargaBbm) + ' per liter.</div>' : '') +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">' + ic('kunci') + 'Serahkan kunci</button></div>' +
      '</form>');
  }

  function gauge(keluar, sekarang) {
    // busur 180 derajat, jarum = level sekarang, tanda tipis = level saat keluar
    function titik(persen, r) {
      var a = Math.PI * (1 - persen / 100);
      return [100 + r * Math.cos(a), 100 - r * Math.sin(a)];
    }
    var t = titik(sekarang, 72), m = titik(keluar, 84), m2 = titik(keluar, 70);
    var ticks = '';
    for (var i = 0; i <= 8; i++) {
      var a = titik(i * 12.5, 84), b = titik(i * 12.5, i % 4 === 0 ? 74 : 78);
      ticks += '<line x1="' + a[0] + '" y1="' + a[1] + '" x2="' + b[0] + '" y2="' + b[1] + '" stroke="#5d635f" stroke-width="1.5"/>';
    }
    var kurang = sekarang < keluar;
    return '<svg viewBox="0 0 200 112" aria-hidden="true">' +
      '<path d="M16 100 A84 84 0 0 1 184 100" fill="none" stroke="#2a2e2b" stroke-width="10" stroke-linecap="round"/>' +
      ticks +
      '<line x1="' + m[0] + '" y1="' + m[1] + '" x2="' + m2[0] + '" y2="' + m2[1] + '" stroke="#e8c547" stroke-width="3" stroke-linecap="round"/>' +
      '<line x1="100" y1="100" x2="' + t[0] + '" y2="' + t[1] + '" stroke="' + (kurang ? '#f26d6d' : '#f1f3f1') + '" stroke-width="2.5" stroke-linecap="round"/>' +
      '<circle cx="100" cy="100" r="6" fill="#f1f3f1"/>' +
      '<text x="12" y="112" fill="#7d847f" font-size="10" font-family="Consolas, monospace">E</text>' +
      '<text x="182" y="112" fill="#7d847f" font-size="10" font-family="Consolas, monospace">F</text></svg>';
  }

  function modalKembali(id) {
    var k = cariKontrak(id), u = cariKendaraan(k.plat);
    var bbmKeluar = k.keluar ? k.keluar.bbm : 100;
    var odoKeluar = k.keluar ? k.keluar.odometer : u.odometer;
    bukaModal('Terima kembali · ' + k.id,
      '<form class="sheet" data-form="kontrak-kembali" data-tagihan><input type="hidden" name="id" value="' + k.id + '">' +
        '<div class="form">' +
          '<div style="display:flex; align-items:center; gap:12px">' + plat(k.plat, 'plate--lg') + '<div><div class="cell-main">' + esc(k.merk) + '</div><div class="cell-sub">dari ' + esc(k.pelanggan) + ' · jadwal kembali ' + waktu(k.selesai) + '</div></div></div>' +
          '<div class="form-row"><label class="field"><span>Odometer kembali</span><input class="input mono" name="odo" inputmode="numeric" required value="' + odoKeluar + '"><small>Saat keluar ' + ribuan(odoKeluar) + ' km</small></label>' +
          '<label class="field"><span>BBM <b class="mono" data-bbm-teks>' + bbmKeluar + '%</b></span><input type="range" name="bbm" min="0" max="100" step="5" value="' + bbmKeluar + '" data-bbm><small>Saat keluar ' + bbmKeluar + '%</small></label></div>' +
          '<div class="check-grid"><label class="check"><input type="checkbox" name="stnk" checked>STNK kembali</label><label class="check"><input type="checkbox" name="ban" checked>Ban serep dan dongkrak</label></div>' +
          '<label class="field"><span>Biaya kerusakan baru</span><input class="input mono" name="kerusakan" inputmode="numeric" placeholder="0"><small>Bandingkan dengan catatan saat keluar: ' + esc(k.keluar && k.keluar.catatan ? k.keluar.catatan : 'tidak ada catatan') + '</small></label>' +
          '<label class="field"><span>Catatan pemeriksaan</span><textarea class="input" name="catatan"></textarea></label>' +
        '</div>' +
        '<div><div class="gauge"><div class="gauge-label"><span>Bahan bakar</span><span>' + u.tangki + ' liter</span></div><div data-gauge>' + gauge(bbmKeluar, bbmKeluar) + '</div>' +
          '<div class="gauge-read"><span>keluar ' + bbmKeluar + '%</span><strong data-gauge-angka>' + bbmKeluar + '%</strong></div></div>' +
          '<div data-rincian></div>' +
          '<div class="form-foot" style="margin-top:12px"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Terima unit</button></div>' +
        '</div>' +
      '</form>', true);
    hitungTagihan();
  }

  function hitungTagihan() {
    var f = $('#modalBody form[data-tagihan]');
    if (!f) return;
    var k = cariKontrak(f.querySelector('[name=id]').value); // f.id adalah atribut id form, bukan input
    var bbm = +f.bbm.value;
    var bbmKeluar = k.keluar ? k.keluar.bbm : 100;
    var menitTelat = (tgl(S.sekarang) - tgl(k.selesai)) / 60000;
    var jamTelat = menitTelat > 0 ? Math.ceil(menitTelat / 60) : 0;
    var denda = jamTelat <= 0 ? 0 : jamTelat <= 3 ? jamTelat * k.dendaPerJam : Math.ceil(jamTelat / 24) * (k.tarifHarian + k.tarifSopir);
    var kurang = Math.max(0, bbmKeluar - bbm);
    var liter = Math.round(kurang / 100 * k.tangki);
    var biayaBbm = k.sopir ? 0 : liter * S.ringkasan.hargaBbm;
    var rusak = +(f.kerusakan.value || '0').replace(/\D/g, '');
    var total = k.biayaDasar + denda + biayaBbm + rusak;
    var sisa = total - k.uangMuka;

    $('[data-gauge]', f).innerHTML = gauge(bbmKeluar, bbm);
    $('[data-gauge-angka]', f).textContent = bbm + '%';
    $('[data-rincian]', f).innerHTML = '<div class="bill">' +
      '<div class="bill-row"><span>Sewa ' + k.hari + ' hari' + (k.sopir ? ' dengan sopir' : '') + '</span><span class="num">' + rp(k.biayaDasar) + '</span></div>' +
      '<div class="bill-row' + (denda ? ' is-extra' : '') + '"><span>' + (jamTelat ? 'Terlambat ' + jamTelat + ' jam' + (jamTelat > 3 ? ', dihitung ' + Math.ceil(jamTelat / 24) + ' hari' : '') : 'Tepat waktu') + '</span><span class="num">' + rp(denda) + '</span></div>' +
      '<div class="bill-row' + (biayaBbm ? ' is-extra' : '') + '"><span>' + (k.sopir ? 'BBM ditanggung paket sopir' : 'Kurang BBM ' + liter + ' liter') + '</span><span class="num">' + rp(biayaBbm) + '</span></div>' +
      '<div class="bill-row' + (rusak ? ' is-extra' : '') + '"><span>Kerusakan</span><span class="num">' + rp(rusak) + '</span></div>' +
      '<div class="bill-row"><span>Uang muka</span><span class="num">−' + rp(k.uangMuka) + '</span></div>' +
      '<div class="bill-total"><span>Dibayar sekarang</span><strong>' + rp(Math.max(0, sisa)) + '</strong></div></div>';
  }

  // ------------------------------------------------------------------
  // Denah parkir
  // ------------------------------------------------------------------
  function denah(mini) {
    var zona = S.parkir.zona.map(function (z) {
      var slot = S.parkir.slot.filter(function (s) { return s.zona === z.zona; });
      var bays = slot.map(function (s) {
        if (!s.plat) {
          return '<div class="bay"><div class="bay-code">' + s.kode + '</div><div class="bay-empty">Kosong</div></div>';
        }
        var ket = s.penghuni === 'ARMADA' ? (cariKendaraan(s.plat) || {}).merk || s.keterangan : s.keterangan;
        var tag = mini ? 'div' : 'button';
        return '<' + tag + ' class="bay is-filled"' + (mini ? '' : ' data-act="bay" data-id="' + esc(s.kode) + '"') + '>' +
          '<div class="bay-top"><span class="bay-code">' + s.kode + '</span>' + (s.penghuni === 'JAMINAN' ? '<span class="bay-code">jaminan</span>' : '') + '</div>' +
          plat(s.plat, s.penghuni === 'ARMADA' ? '' : 'plate--tamu') +
          '<div class="bay-desc">' + esc(ket || '') + '</div></' + tag + '>';
      }).join('');
      return '<div><div class="zone-head"><div class="zone-name"><span class="zone-letter">' + z.prefix + '</span><span class="zone-title">' + esc(z.label) + '</span></div>' +
        '<span class="zone-meter">' + z.terisi + ' dari ' + z.kapasitas + ' terisi</span></div><div class="bays">' + bays + '</div></div>';
    }).join('');
    return '<div class="lot' + (mini ? ' lot--mini' : '') + '">' + zona + '</div>';
  }

  HALAMAN.parkir = function () {
    var total = 0, isi = 0;
    S.parkir.zona.forEach(function (z) { total += z.kapasitas; isi += z.terisi; });
    return kepala('Denah parkir', isi + ' dari ' + total + ' bay terisi · unit yang sedang disewa tidak memakai bay',
        '<button class="btn btn--secondary" data-act="tambah-bay">' + ic('plus') + 'Tambah bay</button>' +
        '<button class="btn btn--primary" data-act="titip-jaminan">' + ic('parkir') + 'Titip jaminan</button>') +
      '<div class="card card-pad">' + denah(false) + '</div>';
  };

  function modalBay(kode) {
    var s = S.parkir.slot.filter(function (x) { return x.kode === kode; })[0];
    if (!s || !s.plat) return;
    var k = s.penghuni === 'ARMADA' ? cariKendaraan(s.plat) : null;
    bukaModal('Bay ' + s.kode,
      '<div class="form"><div style="display:flex; align-items:center; gap:12px">' + plat(s.plat, 'plate--lg' + (k ? '' : ' plate--tamu')) +
        '<div><div class="cell-main">' + esc(k ? k.merk : s.keterangan) + '</div><div class="cell-sub">' +
        ({ ARMADA: 'Unit armada', TAMU: 'Kendaraan tamu', JAMINAN: 'Barang jaminan' })[s.penghuni] + ' · masuk ' + waktu(s.masuk) + '</div></div></div>' +
        (k ? '<div class="hint">Unit armada keluar dari bay lewat serah terima kunci di kontrak sewa.</div>' : '') +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Tutup</button>' +
        (k ? '<button class="btn btn--secondary" data-go="armada">Lihat armada</button>'
           : '<button class="btn btn--primary" data-act="parkir-keluar" data-id="' + esc(s.plat) + '">' + ic('keluar') + 'Keluarkan dari parkir</button>') +
        '</div></div>');
  }

  // ------------------------------------------------------------------
  // Armada
  // ------------------------------------------------------------------
  HALAMAN.armada = function () {
    var kartu = S.armada.map(function (k) {
      var awalServis = k.kmServis - 10000;
      var persenServis = Math.min(100, Math.max(0, (k.odometer - awalServis) / 100));
      var sisaKm = k.kmServis - k.odometer;
      var st = k.status === 'TERSEDIA' ? status('Tersedia', 'good') : k.status === 'DISEWA' ? status('Disewa', 'accent') : status('Perawatan', 'warn');
      var tombol = [];
      if (k.status === 'TERSEDIA') {
        tombol.push('<button class="btn btn--secondary btn--sm" data-act="kontrak-baru" data-plat="' + esc(k.plat) + '">' + ic('kontrak') + 'Sewakan</button>');
        tombol.push('<button class="btn btn--ghost btn--sm" data-act="armada-rawat" data-id="' + esc(k.plat) + '">' + ic('servis') + 'Perawatan</button>');
      }
      if (k.status === 'PERAWATAN') tombol.push('<button class="btn btn--primary btn--sm" data-act="selesai-rawat" data-id="' + esc(k.plat) + '">' + ic('cek') + 'Selesai perawatan</button>');
      if (!k.gps) tombol.push('<button class="btn btn--ghost btn--sm" data-act="armada-gps" data-id="' + esc(k.plat) + '">' + ic('gps') + 'Pasang GPS</button>');
      if (k.gps && k.status === 'DISEWA') tombol.push('<button class="btn ' + (k.mesinDiputus ? 'btn--secondary' : 'btn--danger') + ' btn--sm" data-act="mesin" data-id="' + esc(k.plat) + '">' + ic('mesin') + (k.mesinDiputus ? 'Izinkan mesin menyala' : 'Putus mesin') + '</button>');

      return '<article class="card unit">' +
        '<div class="unit-top">' + plat(k.plat, 'plate--lg') + st + '</div>' +
        '<div><div class="unit-name">' + esc(k.merk) + '</div><div class="unit-sub">' + esc(k.labelKategori) + ' · ' + k.tahun + ' · ' + k.penumpang + ' penumpang' + (k.gps ? ' · GPS' + (k.mesinDiputus ? ', mesin diputus' : '') : '') + '</div></div>' +
        '<dl class="spec"><div><dt>Tarif harian</dt><dd>' + rp(k.tarifHarian) + '</dd></div><div><dt>Sopir</dt><dd>' + rp(k.tarifSopir) + '</dd></div>' +
          '<div><dt>Denda per jam</dt><dd>' + rp(k.dendaPerJam) + '</dd></div><div><dt>Bay</dt><dd>' + (k.slot || 'di jalan') + '</dd></div></dl>' +
        '<div><div class="meter-label"><span>Servis berikut di ' + ribuan(k.kmServis) + ' km</span><span class="mono">' + (sisaKm > 0 ? 'sisa ' + ribuan(sisaKm) + ' km' : 'lewat ' + ribuan(-sisaKm) + ' km') + '</span></div>' +
          '<div class="meter' + (sisaKm <= 0 ? ' is-bad' : sisaKm < 1500 ? ' is-warn' : '') + '"><span style="width:' + persenServis + '%"></span></div></div>' +
        '<div><div class="meter-label"><span>BBM terakhir</span><span class="mono">' + k.bbm + '% · ' + ribuan(k.odometer) + ' km</span></div>' +
          '<div class="meter' + (k.bbm < 25 ? ' is-warn' : '') + '"><span style="width:' + k.bbm + '%"></span></div></div>' +
        '<div class="unit-actions">' + tombol.join('') + '</div>' +
      '</article>';
    }).join('');
    var r = S.ringkasan;
    return kepala('Armada', r.total + ' unit · ' + r.tersedia + ' siap jalan · ' + r.disewa + ' disewa · ' + r.perawatan + ' perawatan',
        '<button class="btn btn--primary" data-act="tambah-unit">' + ic('plus') + 'Tambah unit</button>') +
      '<div class="fleet">' + kartu + '</div>';
  };

  // ------------------------------------------------------------------
  // Buku kas
  // ------------------------------------------------------------------
  HALAMAN.kas = function () {
    var baris = S.kas.riwayat.map(function (t) {
      var masuk = t.jenis === 'MASUK';
      return '<tr><td class="num">' + waktu(t.waktu) + '</td><td>' + esc(t.keterangan) + '</td>' +
        '<td class="r num amount-in">' + (masuk ? rp(t.jumlah) : '') + '</td><td class="r num amount-out">' + (masuk ? '' : rp(t.jumlah)) + '</td>' +
        '<td class="r num">' + rp(t.saldoSetelah) + '</td></tr>';
    }).join('');
    return kepala('Buku kas', 'Uang muka, pelunasan, dan biaya perawatan tercatat otomatis') +
      '<div class="stats" style="grid-template-columns:repeat(3,minmax(0,1fr))">' +
        stat('Saldo kas', '<span class="num">' + rp(S.kas.saldo) + '</span>', '', 'per ' + waktu(S.sekarang)) +
        stat('Masuk hari ini', '<span class="num">' + rp(S.ringkasan.masukHariIni) + '</span>', '', 'total tercatat ' + rp(S.kas.masuk)) +
        stat('Total keluar', '<span class="num">' + rp(S.kas.keluar) + '</span>', '', 'perawatan dan pengembalian uang muka') +
      '</div>' +
      '<div class="section"><div class="section-head"><h2>Transaksi</h2><span class="muted">80 terakhir</span></div>' +
      '<div class="card table-wrap"><table><thead><tr><th>Waktu</th><th>Keterangan</th><th class="r">Masuk</th><th class="r">Keluar</th><th class="r">Saldo</th></tr></thead><tbody>' +
      (baris || '<tr><td colspan="5" class="empty">Belum ada transaksi</td></tr>') + '</tbody></table></div></div>';
  };

  // ------------------------------------------------------------------
  // Aksi klik
  // ------------------------------------------------------------------
  var AKSI = {
    'kontrak-baru': function (d) { modalKontrakBaru(d.pelanggan, d.plat); },
    'serah': function (d) { modalSerah(d.id); },
    'kembali': function (d) { modalKembali(d.id); },
    'batal': function (d) {
      var k = cariKontrak(d.id);
      bukaModal('Batalkan ' + k.id,
        '<form class="form" data-form="kontrak-batal"><input type="hidden" name="id" value="' + k.id + '">' +
        '<p>' + esc(k.pelanggan) + ' · ' + esc(k.merk) + ' · ' + waktu(k.mulai) + '</p>' +
        (k.uangMuka ? '<label class="check"><input type="checkbox" name="refund">Kembalikan uang muka ' + rp(k.uangMuka) + ' dari kas</label>' : '') +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Jangan batalkan</button><button class="btn btn--primary" type="submit">Batalkan kontrak</button></div></form>');
    },
    'filter-kontrak': function (d) { filterKontrak = d.id; render(); },
    'tamu-layani': function (d) { aksi('tamu-layani', { id: d.id }); },
    'tamu-selesai': function (d) {
      bukaModal('Selesaikan kunjungan',
        '<form class="form" data-form="tamu-selesai"><input type="hidden" name="id" value="' + d.id + '">' +
        '<label class="field"><span>Hasil kunjungan</span><textarea class="input" name="catatan" placeholder="Misalnya: booking Avanza 3 hari, DP via transfer"></textarea></label>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Selesai</button></div></form>');
    },
    'daftar-dari-tamu': function (d) {
      var t = S.tamu.filter(function (x) { return String(x.id) === d.id; })[0];
      modalDaftarPelanggan({ nama: t.nama, hp: t.hp });
    },
    'daftar-pelanggan': function () { modalDaftarPelanggan(); },
    'pilih-pelanggan': function (d) { pelangganTerpilih = d.id; render(); },
    'hitam-masuk': function (d) {
      bukaModal('Masukkan daftar hitam',
        '<form class="form" data-form="pelanggan-hitam"><input type="hidden" name="id" value="' + d.id + '"><input type="hidden" name="masuk" value="true">' +
        '<label class="field"><span>Alasan</span><input class="input" name="alasan" required placeholder="Misalnya: unit telat 3 hari tanpa kabar"></label>' +
        '<p class="muted" style="font-size:13px">Penyewa di daftar hitam tidak bisa membuat kontrak baru, baik lepas kunci maupun dengan sopir.</p>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Simpan</button></div></form>');
    },
    'hitam-keluar': function (d) { aksi('pelanggan-hitam', { id: d.id, masuk: false }); },
    'bay': function (d) { modalBay(d.id); },
    'parkir-keluar': function (d) { aksi('parkir-keluar', { plat: d.id }); },
    'titip-jaminan': function () {
      bukaModal('Titip jaminan kendaraan',
        '<form class="form" data-form="parkir-jaminan"><label class="field"><span>Plat kendaraan jaminan</span><input class="input mono" name="plat" required placeholder="M 4521 ZA"></label>' +
        '<label class="field"><span>Keterangan</span><input class="input" name="keterangan" required placeholder="Jaminan SW-0007 · Honda Vario"></label>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Parkir di zona B</button></div></form>');
    },
    'tambah-bay': function () {
      bukaModal('Tambah bay parkir',
        '<form class="form" data-form="parkir-tambah"><label class="field"><span>Zona</span><select class="input" name="zona">' +
        S.parkir.zona.map(function (z) { return '<option value="' + z.zona + '">' + z.prefix + ' · ' + esc(z.label) + '</option>'; }).join('') + '</select></label>' +
        '<label class="field"><span>Jumlah bay baru</span><input class="input mono" name="jumlah" value="2" inputmode="numeric"></label>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Tambah</button></div></form>');
    },
    'tambah-unit': function () {
      bukaModal('Tambah unit armada',
        '<form class="form" data-form="armada-tambah">' +
        '<div class="form-row"><label class="field"><span>Plat nomor</span><input class="input mono" name="plat" required placeholder="M 1234 SM"></label>' +
        '<label class="field"><span>Kelas</span><select class="input" name="kategori"><option value="LCGC">LCGC</option><option value="KELUARGA" selected>MPV keluarga</option><option value="MEDIUM">MPV menengah</option><option value="PREMIUM">Premium</option></select></label></div>' +
        '<label class="field"><span>Merk dan tipe</span><input class="input" name="merk" required placeholder="Toyota Avanza 1.5 G"></label>' +
        '<div class="form-row"><label class="field"><span>Tahun</span><input class="input mono" name="tahun" required value="2023"></label>' +
        '<label class="field"><span>Odometer</span><input class="input mono" name="odo" required value="0"></label></div>' +
        '<label class="field"><span>Tarif harian lepas kunci</span><input class="input mono" name="tarif" required placeholder="400000"></label>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Tambah unit</button></div></form>');
    },
    'armada-rawat': function (d) { aksi('armada-rawat', { plat: d.id }); },
    'armada-gps': function (d) { aksi('armada-gps', { plat: d.id }); },
    'selesai-rawat': function (d) {
      var k = cariKendaraan(d.id);
      bukaModal('Selesai perawatan · ' + k.plat,
        '<form class="form" data-form="armada-selesai-rawat"><input type="hidden" name="plat" value="' + esc(k.plat) + '">' +
        '<label class="field"><span>Biaya bengkel</span><input class="input mono" name="biaya" value="' + k.biayaServis + '"><small>Perkiraan servis berkala ' + esc(k.labelKategori) + ' ' + rp(k.biayaServis) + ', dicatat sebagai pengeluaran kas</small></label>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Kembalikan ke zona A</button></div></form>');
    },
    'mesin': function (d) {
      var k = cariKendaraan(d.id);
      if (k.mesinDiputus) { aksi('armada-mesin', { plat: k.plat, putus: false }); return; }
      bukaModal('Putus mesin ' + k.plat,
        '<form class="form" data-form="armada-mesin"><input type="hidden" name="plat" value="' + esc(k.plat) + '"><input type="hidden" name="putus" value="true">' +
        '<div class="hint is-warn">Pakai hanya bila unit diduga dibawa kabur dan posisi GPS menunjukkan mobil sedang berhenti. Mematikan mesin saat melaju bisa mencelakai orang di jalan. Hubungi penyewa dan laporkan ke polisi lebih dulu.</div>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" type="submit">Kirim perintah</button></div></form>');
    }
  };

  document.addEventListener('click', function (e) {
    var go = e.target.closest('[data-go]');
    if (go) { tutupModal(); pindah(go.dataset.go); return; }
    var nav = e.target.closest('.nav-item');
    if (nav) { pindah(nav.dataset.page); return; }
    if (e.target.closest('[data-close]') || e.target.id === 'modal') { tutupModal(); return; }
    var el = e.target.closest('[data-act]');
    if (el && AKSI[el.dataset.act]) AKSI[el.dataset.act](el.dataset);
  });

  document.addEventListener('submit', function (e) {
    var f = e.target.closest('form[data-form]');
    if (!f) return;
    e.preventDefault();
    kirimForm(f);
  });

  function kirimForm(f) {
    var data = {};
    $$('input, select, textarea', f).forEach(function (el) {
      if (!el.name) return;
      if (el.type === 'checkbox') data[el.name] = el.checked;
      else if (el.type === 'radio') { if (el.checked) data[el.name] = el.value; }
      else data[el.name] = el.value;
    });
    var auto = f.hasAttribute('data-auto');
    var simpanFokus = f.dataset.form === 'tamu-catat';
    aksi(f.dataset.form, data, { tutup: !auto }).then(function (r) {
      if (r && r.ok && simpanFokus) { var n = $('form[data-form="tamu-catat"] [name=nama]'); if (n) n.focus(); }
    });
  }

  document.addEventListener('change', function (e) {
    var f = e.target.closest('form[data-auto]');
    if (f) kirimForm(f);
    if (e.target.name === 'jenis') {
      var korp = e.target.value === 'KORPORAT';
      var box = $('[data-instansi]');
      box.hidden = !korp;
      box.querySelector('input').required = korp;
      $('[data-label-nama]').textContent = korp ? 'Nama penanggung jawab sesuai KTP' : 'Nama sesuai KTP';
    }
    if (e.target.closest('form[data-hitung]')) hitungKontrakBaru();
  });

  document.addEventListener('input', function (e) {
    if (e.target.id === 'cariPelanggan') {
      cariPelanggan = e.target.value;
      var pos = e.target.selectionStart;
      render();
      var c = $('#cariPelanggan');
      c.focus();
      c.setSelectionRange(pos, pos);
      return;
    }
    if (e.target.hasAttribute('data-bbm')) {
      var t = e.target.closest('form').querySelector('[data-bbm-teks]');
      if (t) t.textContent = e.target.value + '%';
    }
    if (e.target.closest('form[data-tagihan]')) hitungTagihan();
    if (e.target.closest('form[data-hitung]')) hitungKontrakBaru();
  });

  function pindah(h) {
    halaman = h;
    if (location.hash !== '#' + h) history.replaceState(null, '', '#' + h);
    render();
    $('#main').focus();
    window.scrollTo(0, 0);
  }

  // Simpan dan muat (P12-P13): peringatan bila perubahan belum disimpan
  function simpan() { aksi('simpan', {}, { tutup: false }); }
  $('#btnSimpan').addEventListener('click', simpan);
  $('#btnMuat').addEventListener('click', function () {
    if (S && S.belumDisimpan) {
      bukaModal('Muat data terakhir',
        '<div class="form"><p>Ada perubahan yang belum disimpan. Perubahan itu akan hilang bila data terakhir dimuat.</p>' +
        '<div class="form-foot"><button type="button" class="btn btn--ghost" data-close>Batal</button><button class="btn btn--primary" id="yakinMuat">Muat dan buang perubahan</button></div></div>');
      $('#yakinMuat').addEventListener('click', function () { aksi('muat'); });
    } else {
      aksi('muat', {}, { tutup: false });
    }
  });

  document.addEventListener('keydown', function (e) {
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') { e.preventDefault(); simpan(); }
    if (e.key === 'Escape' && !$('#modal').hidden) tutupModal();
  });

  window.addEventListener('beforeunload', function (e) {
    if (S && S.belumDisimpan) { e.preventDefault(); e.returnValue = ''; }
  });

  window.addEventListener('hashchange', function () {
    var h = location.hash.replace('#', '');
    if (h && h !== halaman) { halaman = h; render(); }
  });

  // Segarkan tiap 30 detik agar jam, waktu tunggu, dan keterlambatan tetap benar
  setInterval(function () {
    var sibuk = !$('#modal').hidden || (document.activeElement && /INPUT|SELECT|TEXTAREA/.test(document.activeElement.tagName));
    if (!sibuk) muatState();
  }, 30000);

  muatState();
})();
