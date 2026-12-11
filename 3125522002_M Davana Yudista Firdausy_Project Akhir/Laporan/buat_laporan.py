"""Menyusun laporan proyek akhir (.docx) dengan format yang sama seperti laporan praktikum P1-P15.

Jalankan dari folder proyek:
    python Laporan/buat_gambar.py
    python Laporan/buat_laporan.py
"""
import os

from docx import Document
from docx.enum.section import WD_ORIENT  # noqa: F401  (dipakai bila ingin landscape)
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor, Emu

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GAMBAR = os.path.join(ROOT, "Laporan", "gambar")
KELUARAN = os.path.join(ROOT, "Laporan", "3125522002_M Davana Yudista Firdausy_Laporan Project Akhir.docx")

FONT = "Times New Roman"
MONO = "Consolas"
LEBAR_ISI = Cm(17.8)

nomor_gambar = [0]
nomor_tabel = [0]


# ------------------------------------------------------------------ helper format
def set_font(run, size=None, bold=None, italic=None, mono=False, color=None):
    run.font.name = MONO if mono else FONT
    rpr = run._element.get_or_add_rPr()
    rfonts = rpr.find(qn("w:rFonts"))
    if rfonts is None:
        rfonts = OxmlElement("w:rFonts"); rpr.append(rfonts)
    for a in ("w:ascii", "w:hAnsi", "w:cs", "w:eastAsia"):
        rfonts.set(qn(a), MONO if mono else FONT)
    if size: run.font.size = Pt(size)
    if bold is not None: run.font.bold = bold
    if italic is not None: run.font.italic = italic
    if color: run.font.color.rgb = RGBColor.from_string(color)


def spasi(p, before=0, after=3, line=1.15):
    pf = p.paragraph_format
    pf.space_before = Pt(before); pf.space_after = Pt(after); pf.line_spacing = line


def teks_kaya(p, teks, size=10, mono_default=False):
    """Teks dengan penanda sederhana: **tebal**, `kode`, _miring_."""
    import re
    bagian = re.split(r"(\*\*[^*]+\*\*|`[^`]+`|_[^_]+_)", teks)
    for b in bagian:
        if not b:
            continue
        if b.startswith("**"):
            set_font(p.add_run(b[2:-2]), size, bold=True)
        elif b.startswith("`"):
            set_font(p.add_run(b[1:-1]), size - 1, mono=True)
        elif b.startswith("_") and b.endswith("_") and len(b) > 2:
            set_font(p.add_run(b[1:-1]), size, italic=True)
        else:
            set_font(p.add_run(b), size, mono=mono_default)


def garis_bawah(p, tebal=8):
    ppr = p._p.get_or_add_pPr()
    bdr = OxmlElement("w:pBdr")
    b = OxmlElement("w:bottom")
    b.set(qn("w:val"), "single"); b.set(qn("w:sz"), str(tebal)); b.set(qn("w:space"), "1"); b.set(qn("w:color"), "000000")
    bdr.append(b); ppr.append(bdr)


def judul_bagian(doc, teks):
    p = doc.add_paragraph(style="Heading 1")
    set_font(p.add_run(teks.upper()), 11, bold=True, color="000000")
    spasi(p, before=10, after=6)
    p.paragraph_format.keep_with_next = True
    garis_bawah(p)
    return p


def sub_judul(doc, teks):
    p = doc.add_paragraph(style="Heading 2")
    set_font(p.add_run(teks), 10.5, bold=True, color="000000")
    spasi(p, before=6, after=3)
    p.paragraph_format.keep_with_next = True
    return p


def paragraf(doc, teks, size=10, align=WD_ALIGN_PARAGRAPH.JUSTIFY):
    p = doc.add_paragraph()
    teks_kaya(p, teks, size)
    p.alignment = align
    spasi(p, after=4)
    return p


def butir(doc, teks, size=10, nomor=False):
    p = doc.add_paragraph(style="List Number" if nomor else "List Bullet")
    teks_kaya(p, teks, size)
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    spasi(p, after=2)
    return p


def shading(cell, warna):
    tcpr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear"); shd.set(qn("w:color"), "auto"); shd.set(qn("w:fill"), warna)
    tcpr.append(shd)


def margin_sel(table, atas=60, kiri=90):
    tblpr = table._tbl.tblPr
    mar = OxmlElement("w:tblCellMar")
    for sisi, v in (("top", atas), ("bottom", atas), ("left", kiri), ("right", kiri)):
        e = OxmlElement(f"w:{sisi}"); e.set(qn("w:w"), str(v)); e.set(qn("w:type"), "dxa"); mar.append(e)
    tblpr.append(mar)


def lebar_kolom(table, lebar_cm):
    table.autofit = False
    for row in table.rows:
        for i, w in enumerate(lebar_cm):
            row.cells[i].width = Cm(w)
    grid = table._tbl.tblGrid
    for i, gc in enumerate(grid.findall(qn("w:gridCol"))):
        gc.set(qn("w:w"), str(int(lebar_cm[i] * 567)))


def isi_sel(cell, teks, size=9, bold=False, align=WD_ALIGN_PARAGRAPH.LEFT):
    cell.text = ""
    p = cell.paragraphs[0]
    if bold:
        set_font(p.add_run(teks), size, bold=True)
    else:
        teks_kaya(p, teks, size)
    p.alignment = align
    spasi(p, after=0, line=1.05)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def keterangan_tabel(doc, teks):
    nomor_tabel[0] += 1
    p = doc.add_paragraph()
    set_font(p.add_run(f"Tabel {nomor_tabel[0]}. "), 9, bold=True)
    set_font(p.add_run(teks), 9)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    spasi(p, before=4, after=2)
    p.paragraph_format.keep_with_next = True


def tabel(doc, header, baris, lebar, judul=None, size=9, tengah=()):
    if judul:
        keterangan_tabel(doc, judul)
    t = doc.add_table(rows=1, cols=len(header))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    margin_sel(t)
    for i, h in enumerate(header):
        isi_sel(t.rows[0].cells[i], h, size, bold=True, align=WD_ALIGN_PARAGRAPH.CENTER)
        shading(t.rows[0].cells[i], "D9D9D9")
    trpr = t.rows[0]._tr.get_or_add_trPr()
    th = OxmlElement("w:tblHeader"); th.set(qn("w:val"), "true"); trpr.append(th)
    for b in baris:
        r = t.add_row().cells
        for i, v in enumerate(b):
            isi_sel(r[i], v, size, align=WD_ALIGN_PARAGRAPH.CENTER if i in tengah else WD_ALIGN_PARAGRAPH.LEFT)
    lebar_kolom(t, lebar)
    jarak = doc.add_paragraph(); spasi(jarak, after=2, line=1.0)
    return t


def gambar(doc, nama_file, keterangan, lebar=LEBAR_ISI):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(os.path.join(GAMBAR, nama_file), width=lebar)
    spasi(p, before=4, after=2, line=1.0)
    p.paragraph_format.keep_with_next = True
    nomor_gambar[0] += 1
    k = doc.add_paragraph()
    set_font(k.add_run(f"Gambar {nomor_gambar[0]}. "), 9, bold=True)
    set_font(k.add_run(keterangan), 9)
    k.alignment = WD_ALIGN_PARAGRAPH.CENTER
    spasi(k, after=8)


def gambar_berdua(doc, kiri, kanan):
    """Dua tangkapan layar berdampingan, masing-masing dengan keterangan."""
    t = doc.add_table(rows=2, cols=2)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, (f, ket) in enumerate((kiri, kanan)):
        c = t.rows[0].cells[i]
        p = c.paragraphs[0]; p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.add_run().add_picture(os.path.join(GAMBAR, f), width=Cm(8.6))
        spasi(p, after=0, line=1.0)
        nomor_gambar[0] += 1
        k = t.rows[1].cells[i].paragraphs[0]
        set_font(k.add_run(f"Gambar {nomor_gambar[0]}. "), 9, bold=True)
        set_font(k.add_run(ket), 9)
        k.alignment = WD_ALIGN_PARAGRAPH.CENTER
        spasi(k, after=6)
    lebar_kolom(t, [8.9, 8.9])
    doc.add_paragraph()


def blok_kode(doc, kode, judul=None):
    if judul:
        p = doc.add_paragraph()
        set_font(p.add_run(judul), 9, bold=True)
        spasi(p, before=2, after=2)
        p.paragraph_format.keep_with_next = True
    t = doc.add_table(rows=1, cols=1)
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    margin_sel(t, atas=80, kiri=140)
    c = t.rows[0].cells[0]
    shading(c, "F2F2F2")
    baris = kode.strip("\n").split("\n")
    c.text = ""
    for i, b in enumerate(baris):
        p = c.paragraphs[0] if i == 0 else c.add_paragraph()
        set_font(p.add_run(b if b else " "), 8, mono=True)
        spasi(p, after=0, line=1.0)
        p.paragraph_format.keep_with_next = i < len(baris) - 1
    lebar_kolom(t, [17.8])
    j = doc.add_paragraph(); spasi(j, after=2, line=1.0)


def tanya_jawab(doc, tanya, jawab):
    p = doc.add_paragraph()
    set_font(p.add_run(tanya), 10, bold=True)
    spasi(p, before=4, after=2)
    p.paragraph_format.keep_with_next = True
    q = doc.add_paragraph()
    set_font(q.add_run("Jawaban: "), 10, bold=True)
    teks_kaya(q, jawab, 10)
    q.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    spasi(q, after=4)


def footer(doc):
    sec = doc.sections[0]
    p = sec.footer.paragraphs[0]
    ppr = p._p.get_or_add_pPr()
    bdr = OxmlElement("w:pBdr"); top = OxmlElement("w:top")
    top.set(qn("w:val"), "single"); top.set(qn("w:sz"), "4"); top.set(qn("w:space"), "1"); top.set(qn("w:color"), "000000")
    bdr.append(top); ppr.append(bdr)
    set_font(p.add_run("Laporan Proyek Akhir Pemrograman Berorientasi Obyek · Sistem Manajemen Rental Mobil · "
                       "PENS PSDKU Sumenep · 2026        Halaman "), 8.5)
    r = p.add_run()
    for tag, txt in (("begin", None), (None, "PAGE"), ("end", None)):
        if tag:
            f = OxmlElement("w:fldChar"); f.set(qn("w:fldCharType"), tag); r._r.append(f)
        else:
            it = OxmlElement("w:instrText"); it.set(qn("xml:space"), "preserve"); it.text = txt; r._r.append(it)
    set_font(r, 8.5)


# ------------------------------------------------------------------ isi laporan
def kepala(doc):
    for teks, size in (("LAPORAN PROYEK AKHIR PEMROGRAMAN BERORIENTASI OBYEK", 13),
                       ("SISTEM MANAJEMEN RENTAL MOBIL: PENERIMAAN TAMU, PARKIR, DAN ARMADA", 11)):
        p = doc.add_paragraph()
        set_font(p.add_run(teks), size, bold=True)
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        spasi(p, after=2)
    garis = doc.add_paragraph(); garis_bawah(garis, 12); spasi(garis, after=6, line=1.0)

    data = [("Nama Mahasiswa", "M. Davana Yudista Firdausy", "Mata Kuliah", "Praktikum PBO (A D3 TI-SM)"),
            ("NRP", "3125522002", "Dosen Pengampu", "Nirwana Haidar Hari, S.Pd., M.Kom."),
            ("Program Studi", "D3 Teknik Informatika", "Institusi / Tahun", "PENS PSDKU Sumenep · 2026")]
    t = doc.add_table(rows=3, cols=6)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    margin_sel(t, atas=50)
    for r, (a, b, c, d) in enumerate(data):
        sel = t.rows[r].cells
        isi_sel(sel[0], a, 10, bold=True); isi_sel(sel[1], ":", 10); isi_sel(sel[2], b, 10, bold=(r == 0))
        isi_sel(sel[3], c, 10, bold=True); isi_sel(sel[4], ":", 10); isi_sel(sel[5], d, 10)
    lebar_kolom(t, [3.2, 0.4, 5.2, 3.2, 0.4, 5.4])
    tblpr = t._tbl.tblPr
    b = OxmlElement("w:tblBorders")
    for sisi in ("top", "bottom", "left", "right"):
        e = OxmlElement(f"w:{sisi}"); e.set(qn("w:val"), "single"); e.set(qn("w:sz"), "6"); e.set(qn("w:color"), "000000"); b.append(e)
    tblpr.append(b)
    doc.add_paragraph()


def bagian_a(doc):
    judul_bagian(doc, "A. Latar Belakang dan Dasar Teori Singkat")
    paragraf(doc, "Usaha rental mobil skala kecil di Indonesia umumnya masih dikelola dengan buku tulis, grup WhatsApp, dan "
             "ingatan pemilik. Masalah yang paling sering muncul adalah unit dipesan dua orang pada jam yang sama, "
             "penyewa yang tidak jelas identitasnya membawa kabur unit, sengketa saat unit kembali karena odometer, "
             "BBM, dan kondisi tidak dicatat, serta uang muka dan pelunasan yang tidak tercatat di kas. Pemberitaan "
             "media otomotif nasional menunjukkan penggelapan mobil rental terjadi berulang, dan pengusaha menyarankan "
             "seleksi penyewa, survei, GPS, dan jaringan sesama rental sebagai pencegahan.")
    paragraf(doc, "Proyek ini awalnya berbentuk game simulasi (_FleetSumenep Tycoon_) dengan waktu dipercepat dan pesanan "
             "acak. Setelah dibandingkan dengan modul praktikum P1–P15 yang membingkai tugas sebagai **sistem informasi** "
             "(aktor, user story, validasi, penyimpanan file, aplikasi berbasis menu), proyek dirombak menjadi "
             "**Sistem Manajemen Rental Mobil** yang dapat dipakai menjalankan rental kecil sungguhan dan sekaligus "
             "menjadi bahan belajar bagi orang yang ingin memulai usaha rental. Kode versi game tetap disimpan di "
             "folder `Arsip_Versi_Game/`.")
    paragraf(doc, "Konsep pemrograman berorientasi objek yang menjadi dasar perancangan:")
    for t in ("**Enkapsulasi dan validasi (P3):** seluruh atribut bersifat `private`; nilai ilegal seperti NIK bukan "
              "16 digit, plat tidak sah, BBM di luar 0–100, atau odometer mundur ditolak sebelum objek berubah.",
              "**Relasi objek (P4):** asosiasi kontrak ke pelanggan dan kendaraan, agregasi sistem terhadap armada dan "
              "pelanggan, serta komposisi kontrak terhadap catatan serah terima dan manajemen parkir terhadap slot.",
              "**Pewarisan, polimorfisme, dan abstraksi (P5–P7):** `Kendaraan` dan `Pelanggan` adalah kelas abstrak; "
              "tiap kelas turunan menghitung denda per jam dan skor risikonya sendiri.",
              "**Exception, koleksi, dan file (P10–P12):** exception buatan sendiri untuk aturan bisnis, koleksi "
              "`LinkedHashMap`/`List`, serta penyimpanan berkas teks yang atomik.",
              "**Integrasi, pengujian, dan demonstrasi (P13–P15):** antarmuka terpisah dari aturan bisnis, penanda data "
              "belum disimpan, dan 19 kasus uji regresi otomatis."):
        butir(doc, t)


def bagian_b(doc):
    judul_bagian(doc, "B. Analisis Kebutuhan Sistem")
    sub_judul(doc, "B.1 Aktor")
    tabel(doc, ["Aktor", "Peran dalam sistem"],
          [["Petugas meja depan", "Mencatat tamu, mendaftarkan pelanggan, memeriksa dokumen, membuat kontrak, serah terima kunci"],
           ["Admin armada", "Menambah unit, mengatur perawatan, memasang GPS, mengatur bay parkir"],
           ["Pemilik usaha", "Memantau ringkasan harian, buku kas, dan daftar hitam penyewa"]],
          [4.2, 13.6], "Aktor sistem")
    sub_judul(doc, "B.2 User Story")
    tabel(doc, ["ID", "User story", "Prioritas"],
          [["US-01", "Sebagai petugas meja depan, saya ingin mencatat setiap tamu beserta keperluannya, sehingga tamu dilayani sesuai urutan datang", "Tinggi"],
           ["US-02", "Sebagai petugas, saya ingin mencentang dokumen penyewa dan melihat skor risikonya, sehingga saya tahu penyewa boleh lepas kunci atau wajib dengan sopir", "Tinggi"],
           ["US-03", "Sebagai petugas, saya ingin sistem menolak jadwal yang bentrok, sehingga satu unit tidak dipesan dua orang", "Tinggi"],
           ["US-04", "Sebagai petugas, saya ingin mencatat odometer, BBM, dan kondisi saat serah terima, sehingga tagihan saat unit kembali dihitung adil", "Tinggi"],
           ["US-05", "Sebagai admin, saya ingin melihat denah parkir, sehingga saya tahu bay kosong untuk unit, kendaraan tamu, dan jaminan", "Sedang"],
           ["US-06", "Sebagai pemilik, saya ingin uang muka dan pelunasan tercatat otomatis di buku kas", "Sedang"]],
          [1.5, 13.8, 2.5], "User story", tengah=(0, 2))
    sub_judul(doc, "B.3 Aturan Bisnis dan Sumber Riset")
    paragraf(doc, "Aturan bisnis hanya diambil dari praktik yang ditemukan sumbernya. Nilai yang merupakan asumsi sistem "
             "ditandai terpisah agar dapat disesuaikan oleh pemilik usaha.")
    tabel(doc, ["Aturan", "Penerapan di sistem", "Sumber"],
          [["Lepas kunci mensyaratkan KTP dan SIM A, sering ditambah KK, NPWP atau ID kerja, dan jaminan", "Daftar periksa dokumen, isian jaminan, `bolehLepasKunci()`", "[1], [2], [3]"],
           ["Survei rumah atau kantor sebelum unit diserahkan", "Atribut `sudahSurvei` menurunkan skor risiko", "[4]"],
           ["Penyewa perorangan lebih berisiko; untuk instansi diminta data penanggung jawab", "Dua kelas turunan `Pelanggan` dengan cara hitung skor berbeda", "[5]"],
           ["GPS disarankan, namun seleksi penyewa dan jaringan sesama rental tetap penting", "GPS per unit, daftar hitam internal, peringatan keselamatan saat memutus mesin", "[6], [7], [8]"],
           ["Terlambat 1–3 jam didenda per jam, lebih dari itu ditagih satu hari", "`KontrakSewa.hitungDenda()`", "[9]"],
           ["Denda Rp 50.000/jam untuk di bawah 2.000 cc dan Rp 75.000/jam untuk 2.000 cc ke atas", "`getDendaPerJam()` tiap kelas mobil", "[10]"],
           ["Catat odometer, BBM, dan kondisi bodi saat ambil dan kembali", "Kelas `CatatanSerahTerima`", "[11], [12]"],
           ["Tarif indikatif Avanza Rp 300–450 ribu/hari, Innova Rp 600–750 ribu/12 jam, Alphard Rp 2,3–2,5 juta/12 jam", "Tarif pada data contoh", "[13], [14]"]],
          [6.6, 8.2, 3.0], "Aturan bisnis dan sumbernya", tengah=(2,))
    tabel(doc, ["Nilai asumsi sistem", "Letak di kode"],
          [["Bobot skor risiko dan batas 60 untuk wajib sopir", "`PelangganPerorangan`, `PelangganKorporat`, `Pelanggan.BATAS_LEPAS_KUNCI`"],
           ["Tarif sopir Rp 150–300 ribu per hari dan biaya servis berkala per kelas", "Kelas turunan `Kendaraan`"],
           ["Harga BBM Rp 10.000 per liter", "`KontrakSewa.HARGA_BBM_PER_LITER`"],
           ["Servis berkala setiap 10.000 km", "`Kendaraan.INTERVAL_SERVIS_KM`"]],
          [8.4, 9.4], "Nilai yang merupakan asumsi sistem")


def bagian_c(doc):
    judul_bagian(doc, "C. Perancangan Kelas (UML Class Diagram)")
    paragraf(doc, "Diagram berikut menunjukkan kelas utama pada paket `model`. `SistemRental` berperan sebagai _facade_ "
             "yang memegang aturan bisnis, sedangkan `ServerRental` dan antarmuka web hanya meneruskan masukan pengguna.")
    # Diagram dipasang di halaman landscape tersendiri agar teksnya terbaca.
    from docx.enum.section import WD_SECTION
    ls = doc.add_section(WD_SECTION.NEW_PAGE)
    ls.orientation = WD_ORIENT.LANDSCAPE
    ls.page_width, ls.page_height = Emu(10692130), Emu(7555865)
    gambar(doc, "uml_class_diagram.png", "Diagram kelas Sistem Manajemen Rental Mobil", lebar=Cm(26.0))
    ps = doc.add_section(WD_SECTION.NEW_PAGE)
    ps.orientation = WD_ORIENT.PORTRAIT
    ps.page_width, ps.page_height = Emu(7555865), Emu(10692130)
    tabel(doc, ["Komponen OOP", "Nama kelas", "Peran"],
          [["Facade", "SistemRental", "Pusat aturan bisnis: armada, pelanggan, kontrak, buku tamu, parkir, dan kas"],
           ["Abstract class", "Kendaraan, Pelanggan", "Menyimpan atribut bersama dan validasi; method abstrak dihitung oleh turunan"],
           ["Subclass", "MobilLCGC, MobilKeluarga, MobilMediumSUV, MobilMewah", "Tarif sopir, denda per jam, kapasitas tangki, dan biaya servis per kelas"],
           ["Subclass", "PelangganPerorangan, PelangganKorporat", "Rumus skor risiko yang berbeda untuk perorangan dan instansi"],
           ["Interface", "PelacakTelemetri, RemoteEngineControl", "Kontrak GPS dan pemutus mesin jarak jauh pada kendaraan"],
           ["Komposisi", "KontrakSewa → CatatanSerahTerima; ManajemenParkir → SlotParkir", "Bagian dibuat dan dimiliki penuh oleh induknya"],
           ["Persistensi", "RepositoriData", "Menyimpan dan memuat seluruh data ke `data/rental_data.txt` secara atomik"],
           ["Exception", "GarasiPenuhException, KendaraanTidakTersediaException, PelangganDitolakException, SaldoKasTidakCukupException", "Pelanggaran aturan bisnis yang wajib ditangani pemanggil"]],
          [3.0, 6.6, 8.2], "Peran kelas dalam sistem")


def bagian_d(doc):
    judul_bagian(doc, "D. Penerapan Konsep OOP Modul P1–P15")
    tabel(doc, ["Modul", "Materi", "Penerapan pada proyek"],
          [["P1", "Analisis kebutuhan", "Aktor dan user story pada bagian B"],
           ["P2", "Class, constructor, method", "`Kendaraan`, `Pelanggan`, `KontrakSewa`, `KunjunganTamu`, `SlotParkir`, `KasPerusahaan`"],
           ["P3", "Enkapsulasi dan validasi", "Atribut `private`; validasi NIK 16 digit, format HP, plat nomor, BBM 0–100, odometer tidak mundur, karakter `|` ditolak"],
           ["P4", "Asosiasi, agregasi, komposisi", "Kontrak → pelanggan dan kendaraan; `SistemRental` → armada; `KontrakSewa` → `CatatanSerahTerima`; `ManajemenParkir` → `SlotParkir`"],
           ["P5", "Inheritance dan `super()`", "`Kendaraan` → 4 kelas mobil; `Pelanggan` → perorangan dan korporat"],
           ["P6", "Polimorfisme", "Overriding `getDendaPerJam()`, `hitungSkorRisiko()`; overloading `hitungBiayaSewa(hari)` dan `hitungBiayaSewa(hari, sopir)`, `hitungDenda()` dan `hitungDenda(waktu)`"],
           ["P7", "Abstract class dan interface", "`Kendaraan` dan `Pelanggan` abstrak; interface `PelacakTelemetri` dan `RemoteEngineControl`"],
           ["P8", "Evaluasi tengah semester", "Pola sistem pengiriman (validasi di superclass, tarif polimorfik) dipakai ulang untuk tarif sewa"],
           ["P9", "UML dan antarmuka web", "Diagram kelas bagian C; `ServerRental` menyajikan halaman dan API JSON untuk jendela JavaFX"],
           ["P10", "Exception", "Empat exception buatan sendiri; langkah yang sudah berjalan dibatalkan bila langkah berikutnya gagal"],
           ["P11", "Collection", "`LinkedHashMap`, `List`, `Collections.unmodifiableList`, `stream().filter()`"],
           ["P12", "File I/O", "`RepositoriData`: format berpemisah `|`, UTF-8, tulis ke berkas sementara lalu dipindahkan"],
           ["P13", "Integrasi menu", "Penanda data belum disimpan, konfirmasi sebelum memuat ulang, pintasan Ctrl+S, error tidak menghentikan aplikasi"],
           ["P14", "Uji regresi dan refactoring", "`TestSistemRental` 19 kasus; bug plat dengan spasi ganda ditemukan oleh uji lalu diperbaiki"],
           ["P15", "Demonstrasi", "Alur demo dari tamu datang sampai unit kembali (bagian H)"]],
          [1.4, 4.0, 12.4], "Pemetaan modul praktikum ke kode proyek", tengah=(0,))


def bagian_e(doc):
    judul_bagian(doc, "E. Implementasi Kode Program")
    sub_judul(doc, "E.1 Polimorfisme Skor Risiko Penyewa")
    paragraf(doc, "Kelas abstrak `Pelanggan` menentukan kapan penyewa boleh lepas kunci, tetapi cara menghitung skor "
             "diserahkan kepada kelas turunan. Penyewa perorangan dinilai dari kelengkapan KK, ID kerja atau NPWP, "
             "survei, dan riwayat sewa.")
    blok_kode(doc, '''
// Pelanggan.java (abstract)
public abstract int hitungSkorRisiko();

public boolean bolehLepasKunci() {
    return !daftarHitam && adaKtp && adaSimA && hitungSkorRisiko() < BATAS_LEPAS_KUNCI;
}

// PelangganPerorangan.java
@Override
public int hitungSkorRisiko() {
    int skor = 10;
    if (!isAdaKk()) skor += 20;
    if (!isAdaIdKerjaAtauNpwp()) skor += 15;
    if (!isSudahSurvei()) skor += 25;
    if (getJumlahSewaSelesai() == 0) skor += 15;
    if (getJumlahSewaSelesai() >= 3) skor -= 10;
    if (isDaftarHitam()) skor = 100;
    return batasi(skor);
}''', "Potongan kode 1. Method abstrak dan overriding skor risiko")
    sub_judul(doc, "E.2 Denda Keterlambatan dan Tagihan BBM")
    paragraf(doc, "Denda mengikuti praktik rental: 1–3 jam dikenakan denda per jam sesuai kelas mobil, lebih dari itu "
             "ditagih per hari. Kekurangan BBM hanya ditagih untuk sewa lepas kunci.")
    blok_kode(doc, '''
public double hitungDenda(LocalDateTime waktuKembali) {
    long jam = jamTerlambat(waktuKembali);
    if (jam <= 0) return 0;
    if (jam <= BATAS_DENDA_PER_JAM) return jam * kendaraan.getDendaPerJam();   // polimorfik
    long hari = (long) Math.ceil(jam / 24.0);
    return hari * (tarifHarianSaatPesan + tarifSopirSaatPesan);
}

public double hitungBiayaBbm(int bbmKembali) {
    if (denganSopir || keluar == null) return 0;
    int kurang = keluar.getBbmPersen() - bbmKembali;
    if (kurang <= 0) return 0;
    double liter = kurang / 100.0 * kendaraan.getKapasitasTangkiLiter();
    return Math.round(liter) * HARGA_BBM_PER_LITER;
}''', "Potongan kode 2. KontrakSewa.hitungDenda() dan hitungBiayaBbm()")
    sub_judul(doc, "E.3 Konsistensi State saat Unit Kembali")
    paragraf(doc, "Saat unit kembali, slot parkir disiapkan lebih dulu. Bila zona penuh, `GarasiPenuhException` dilempar "
             "sebelum kontrak berubah. Bila pencatatan kontrak gagal (misalnya odometer mundur), slot yang sudah "
             "diambil dikembalikan sehingga data tetap konsisten.")
    blok_kode(doc, '''
public synchronized KontrakSewa terimaPengembalian(String idKontrak, int odometer,
        int bbm, ...) throws GarasiPenuhException {
    KontrakSewa ks = kontrak(idKontrak);
    Kendaraan k = ks.getKendaraan();
    CatatanSerahTerima c = new CatatanSerahTerima(waktu, odometer, bbm, stnk,
                                                  banSerep, catatan, biayaKerusakan);

    // Siapkan slot dulu supaya kontrak tidak berubah bila parkir penuh.
    parkir.tempatkan(k.getPlatNomor(), SlotParkir.Zona.ARMADA,
                     SlotParkir.Penghuni.ARMADA, k.getMerk(), waktu);
    try {
        ks.terimaKembali(c);
    } catch (RuntimeException e) {
        parkir.kosongkanPlat(k.getPlatNomor());   // batalkan langkah pertama
        throw e;
    }
    k.catatSerahTerima(odometer, bbm);
    k.setStatus(Kendaraan.Status.TERSEDIA);
    if (ks.getSisaTagihan() > 0) {
        kas.tambahPemasukan(ks.getSisaTagihan(), "Pelunasan " + ks.getId(), waktu);
    }
    if (k.perluServis()) kirimPerawatan(k.getPlatNomor(), waktu);
    return ks;
}''', "Potongan kode 3. SistemRental.terimaPengembalian() (diringkas)")


def bagian_f(doc):
    judul_bagian(doc, "F. Tampilan Aplikasi")
    paragraf(doc, "Antarmuka berjalan di jendela desktop JavaFX (WebView) yang memuat halaman dari server lokal. "
             "Tampilan memakai warna netral dengan satu warna aksen hijau untuk aksi utama, dan setiap kendaraan "
             "ditampilkan sebagai plat nomor hitam agar mudah dikenali. Tangkapan layar diambil dari data contoh "
             "\"Rental Mobil Sumekar\" (6 unit, 5 pelanggan, 5 kontrak, 4 tamu).")
    gambar(doc, "ui_ringkasan.png", "Halaman Ringkasan: unit siap jalan, tamu menunggu, agenda hari ini, unit terlambat, dan denah parkir")
    gambar_berdua(doc, ("ui_tamu.png", "Meja depan: buku tamu dan antrean"),
                  ("ui_kontrak.png", "Kontrak sewa: status, jadwal, dan tagihan"))
    gambar_berdua(doc, ("ui_pelanggan.png", "Pelanggan: dokumen, skor risiko, daftar hitam"),
                  ("ui_parkir.png", "Denah parkir zona A, B, dan C"))
    gambar_berdua(doc, ("ui_armada.png", "Armada: servis, BBM, GPS, pemutus mesin"),
                  ("ui_kas.png", "Buku kas: uang muka dan pelunasan otomatis"))


UJI = [
    ("Kas menolak pengeluaran melebihi saldo", "Saldo Rp 500.000, keluar Rp 600.000", "SaldoKasTidakCukupException; saldo dan riwayat tidak berubah"),
    ("Plat nomor divalidasi dan tidak bisa diubah", "Plat `m  1122   sm`", "Dinormalisasi menjadi `M 1122 SM`; plat tidak sah ditolak"),
    ("Polimorfisme denda per jam per kelas mobil", "Empat kelas mobil", "LCGC dan keluarga Rp 50.000; menengah dan premium Rp 75.000"),
    ("Overloading biaya sewa", "`hitungBiayaSewa(2)` dan `(2, true)`", "Rp 1.500.000 lepas kunci; Rp 1.900.000 dengan sopir"),
    ("NIK dan nomor HP divalidasi", "NIK 5 digit; nomor HP 5 digit", "IllegalArgumentException untuk keduanya"),
    ("Skor risiko turun saat dokumen lengkap", "Centang KK, NPWP, survei", "Skor turun, penyewa boleh lepas kunci"),
    ("Daftar hitam ditolak", "Penyewa di daftar hitam memesan dengan sopir", "PelangganDitolakException walau memakai sopir"),
    ("Skor tinggi wajib dengan sopir", "Hanya KTP dan SIM A, minta lepas kunci", "Ditolak; kontrak dengan sopir berhasil dibuat"),
    ("Jadwal bentrok ditolak", "Unit sama, jam tumpang tindih", "KendaraanTidakTersediaException"),
    ("Serah terima mengosongkan parkir", "Serahkan kunci", "Slot kosong, status unit DISEWA"),
    ("Denda terlambat per jam", "Kembali telat 90 menit", "2 jam × Rp 50.000 = Rp 100.000"),
    ("Terlambat lebih dari 3 jam", "Kembali telat 5 jam", "Ditagih satu hari tarif"),
    ("Kekurangan BBM ditagih", "BBM keluar 100%, kembali 50%", "Biaya BBM Rp 220.000; pelunasan masuk kas"),
    ("Odometer tidak boleh mundur", "Odometer kembali < keluar", "Ditolak; kontrak tetap BERJALAN, slot dikembalikan"),
    ("Zona parkir penuh", "Tambah unit ke zona A yang penuh", "GarasiPenuhException; unit tidak masuk armada"),
    ("Kendaraan tamu keluar parkir", "Kunjungan selesai", "Slot zona B dikosongkan"),
    ("Servis otomatis", "Unit kembali di odometer 20.500 km", "Status PERAWATAN di zona C; selesai servis kembali TERSEDIA"),
    ("Simpan lalu muat", "Simpan ke berkas uji, muat ulang", "Seluruh data sama dengan sebelum disimpan"),
    ("Berkas rusak tidak mengganti data", "Muat berkas berisi plat tidak sah", "IOException; data aktif tidak tersentuh"),
]


def bagian_g(doc):
    judul_bagian(doc, "G. Tabel Hasil Pengujian")
    paragraf(doc, "Pengujian otomatis dijalankan dengan kelas `SourceCode.TestSistemRental` (mode 2 pada `run.ps1`). "
             "Setiap kasus membuat objek baru sehingga hasilnya tidak saling memengaruhi.")
    tabel(doc, ["No", "Skenario", "Aksi / masukan", "Ekspektasi perilaku", "Status"],
          [[str(i + 1), a, b, c, "LULUS"] for i, (a, b, c) in enumerate(UJI)],
          [0.9, 4.6, 4.6, 6.0, 1.7], "Hasil uji regresi otomatis", size=8.5, tengah=(0, 4))
    paragraf(doc, "Selain uji otomatis, alur dijalankan lewat antarmuka web dan API server:")
    tabel(doc, ["No", "Skenario demonstrasi", "Hasil"],
          [["1", "Siti (skor 65) meminta lepas kunci", "Ditolak dengan pesan wajib pakai sopir"],
           ["2", "Rudi (daftar hitam) membuat kontrak", "Ditolak, alasan daftar hitam ditampilkan"],
           ["3", "Memesan Alphard pada jadwal yang sudah dipesan", "Ditolak karena jadwal bentrok"],
           ["4", "Mendaftarkan pelanggan dengan NIK kurang dari 16 digit", "Ditolak oleh validasi"],
           ["5", "Sigra kembali telat 2 jam, BBM 50%, odometer 42.390", "Tagihan Rp 300.000 + denda Rp 100.000 + BBM Rp 180.000 − DP Rp 150.000 = Rp 430.000, sama di layar dan di server"],
           ["6", "Simpan data lalu muat ulang", "Data terbaca kembali dari `data/rental_data.txt`"]],
          [0.9, 7.6, 9.3], "Hasil pengujian demonstrasi lewat antarmuka", tengah=(0,))


def bagian_h(doc):
    judul_bagian(doc, "H. Bukti Eksekusi Pengujian dan Cara Menjalankan")
    gambar(doc, "bukti_uji_regresi.png", "Log eksekusi uji regresi: 19 lulus, 0 gagal", lebar=Cm(13))
    paragraf(doc, "Aplikasi membutuhkan JDK 17; JavaFX SDK 17.0.12 sudah disertakan di folder `lib/`. Jalankan "
             "`.\\run.ps1` dari folder proyek lalu pilih mode:")
    for t in ("**1** – jendela desktop JavaFX (`SourceCode.Launcher`)",
              "**2** – uji regresi otomatis (`SourceCode.TestSistemRental`)",
              "**3** – server saja, lalu buka `http://localhost:8080` di browser"):
        butir(doc, t)
    paragraf(doc, "Alur demonstrasi: catat tamu di meja depan → layani dan daftarkan sebagai pelanggan → centang dokumen "
             "dan lihat skor risiko → buat kontrak (coba lepas kunci untuk skor tinggi) → serahkan kunci dengan "
             "odometer dan BBM → terima kembali dan lihat rincian tagihan serta pelunasan di buku kas.")


def bagian_i(doc):
    judul_bagian(doc, "I. Evaluasi dan Jawaban Pertanyaan")
    tanya_jawab(doc, "Keputusan desain apa yang paling membantu menjaga konsistensi data?",
                "Menempatkan seluruh aturan bisnis di satu _facade_ `SistemRental` dan mengurutkan setiap operasi "
                "berlangkah banyak supaya langkah yang mungkin gagal dijalankan lebih dulu. Contohnya pada "
                "`terimaPengembalian()`, slot parkir diambil sebelum kontrak diubah, dan dikembalikan bila pencatatan "
                "kontrak gagal. Pada `RepositoriData`, berkas dimuat ke objek `SistemRental` baru sehingga berkas rusak "
                "tidak pernah mengganti data yang sedang dipakai.")
    tanya_jawab(doc, "Bagian mana yang paling sulit diubah, dan apa penyebabnya?",
                "Format berkas `rental_data.txt`. Setiap jenis baris (KENDARAAN, PELANGGAN, KONTRAK, SLOT, KAS, dan "
                "lainnya) terikat pada urutan atribut kelasnya, jadi menambah atribut baru berarti mengubah penulis, "
                "pembaca, dan data lama sekaligus. Karena itu pemuatan dibuat tegas: baris yang tidak sesuai langsung "
                "ditolak dengan nomor barisnya.")
    tanya_jawab(doc, "Pengujian apa yang paling kuat membuktikan aplikasi bekerja sesuai kebutuhan?",
                "Uji pengembalian dengan odometer mundur dan uji berkas rusak. Keduanya tidak hanya memastikan "
                "kesalahan ditolak, tetapi juga memeriksa bahwa state sesudahnya tetap sama: kontrak masih BERJALAN, "
                "slot parkir dikembalikan, dan data aktif tidak berubah.")
    tanya_jawab(doc, "Jika fitur baru ditambahkan, kelas mana yang perlu berubah dan mengapa?",
                "Kelas jenis mobil baru, misalnya mobil listrik, cukup menjadi turunan `Kendaraan` dengan tarif dan "
                "denda sendiri tanpa mengubah `KontrakSewa`, karena denda dipanggil secara polimorfik. Aturan baru "
                "untuk penyewa masuk ke turunan `Pelanggan`. Fitur yang mengubah alur, seperti cetak kontrak, "
                "ditambahkan di `SistemRental` dan diekspos lewat `ServerRental`, sedangkan antarmuka hanya menampilkan.")


def bagian_j(doc):
    judul_bagian(doc, "J. Kesimpulan dan Refleksi")
    paragraf(doc, "Sistem Manajemen Rental Mobil berhasil menggabungkan materi P1–P15 ke dalam satu aplikasi yang "
             "menangani alur nyata usaha rental: penerimaan tamu, seleksi penyewa, kontrak dan serah terima, parkir, "
             "armada, serta kas. Seluruh 19 uji regresi lulus dan alur demonstrasi berjalan sesuai perhitungan.")
    for t in ("**Kontribusi yang dapat dibuktikan:** perancangan kelas domain, aturan denda dan BBM berbasis sumber "
              "riset, penyimpanan atomik, antarmuka web, dan rangkaian uji regresi.",
              "**Keputusan desain yang paling dipahami:** memisahkan aturan bisnis dari antarmuka, sehingga logika "
              "yang sama dapat diuji tanpa membuka jendela aplikasi.",
              "**Keterbatasan:** belum ada login per petugas, unggah foto kondisi mobil, cetak kontrak, dan "
              "penyimpanan masih berupa berkas teks tunggal. Bobot skor risiko, tarif sopir, biaya servis, dan harga "
              "BBM adalah asumsi yang perlu disesuaikan oleh pemilik usaha.",
              "**Rencana pengembangan:** migrasi ke basis data relasional (JDBC/MySQL), hak akses per peran, dan "
              "laporan pendapatan bulanan."):
        butir(doc, t)


PUSTAKA = [
    "TRAC Astra. Essential Documents for Renting a Car from TRAC. https://www.trac.astra.co.id/blog/en-tips/essential-documents-for-renting-a-car-from-trac/664",
    "Carmudi Indonesia. Tips Sewa Mobil. https://www.carmudi.co.id/journal/tips-sewa-mobil/",
    "Gridoto. Mau Mudik Lebaran Pakai Mobil Rental, Simak Harga dan Syaratnya. https://www.gridoto.com/amp/224360575/mau-mudik-lebaran-pakai-mobil-rental-simak-harga-dan-syaratnya",
    "Gridoto. Cara Sembodo Rent Car Minimalisir Penggelapan Mobil Rental. https://www.gridoto.com/amp/224103748/cara-sembodo-rent-car-minimalisir-penggelapan-mobil-rental",
    "CNN Indonesia (2025). Viral Bos Rental Didor, Bisnis Sewa Mobil Harus Lebih Jeli. https://www.cnnindonesia.com/otomotif/20250106175656-584-1184313/viral-bos-rental-didor-bisnis-sewa-mobil-harus-lebih-jeli",
    "detikNews. Mobil Rental Rawan Digelapkan, Kapolda Metro Sarankan Pasang GPS. https://news.detik.com/berita/d-5731883/mobil-rental-rawan-digelapkan-kapolda-metro-sarankan-pasang-gps",
    "CNN Indonesia (2025). Pengusaha Ungkap Lokasi Rawan Penggelapan Mobil Rental. https://www.cnnindonesia.com/otomotif/20250108134109-579-1185017/pengusaha-ungkap-lokasi-rawan-penggelapan-mobil-rental",
    "detikOto. Pengusaha Rental Bentuk Tim Buser, Bisa Bantu Cari Unit Bermasalah. https://oto.detik.com/komunitas/d-7387940/pengusaha-rental-bentuk-tim-buser-bisa-bantu-cari-unit-bermasalah-gratis",
    "Carmudi Indonesia. Harga Rental Mobil Jakarta, Bandung, Surabaya. https://www.carmudi.co.id/journal/29-harga-rental-mobil-jakarta-bandung-surabaya/",
    "tiket.com. FAQ Sewa Mobil. https://www.tiket.com/info/sewa-mobil-faq",
    "Discovercars. What to Do Once I Get to My Car. https://www.discovercars.com/id/help/articles/picking-up-your-car/resolving-problems-at-pick-up/what-to-do-once-i-get-to-my-car",
    "EconomyBookings. Important Checklist. https://www.economybookings.com/id/help-center/planning-to-rent/important-checklist",
    "Carmudi Indonesia. Rental Mobil Lampung Terdekat, Lepas Kunci atau dengan Sopir. https://www.carmudi.co.id/journal/rental-mobil-lampung-terdekat-lepas-kunci-atau-dengan-sopir/",
    "Carmudi Indonesia. Harga Sewa Alphard per Hari. https://www.carmudi.co.id/journal/harga-sewa-alphard-per-hari-cocok-buat-mobil-pengantin-atau-si-bos/",
    "OSS Indonesia. KBLI 77100 Aktivitas Penyewaan dan Sewa Guna Usaha Tanpa Hak Opsi Mobil. https://oss.go.id/en/kbli/detail/50c3657b-144c-4d30-8f13-b24fbbca0e5b",
    "Kementerian Perhubungan. Peraturan Menteri Perhubungan Nomor PM 118 Tahun 2018 tentang Penyelenggaraan Angkutan Sewa Khusus. https://www.peraturan.go.id/files/bn1675-2018.pdf",
    "Modul Praktikum Pemrograman Berorientasi Obyek P1–P15, PENS PSDKU Sumenep, 2025/2026.",
]


def bagian_k(doc):
    judul_bagian(doc, "K. Daftar Pustaka")
    for i, t in enumerate(PUSTAKA, 1):
        p = doc.add_paragraph()
        set_font(p.add_run(f"[{i}]  "), 9.5)
        set_font(p.add_run(t), 9.5)
        p.paragraph_format.left_indent = Cm(0.9)
        p.paragraph_format.first_line_indent = Cm(-0.9)
        spasi(p, after=2)


def main():
    doc = Document()
    sec = doc.sections[0]
    sec.page_width, sec.page_height = Emu(7555865), Emu(10692130)   # A4, sama seperti laporan P15
    sec.left_margin = sec.right_margin = Cm(1.6)
    sec.top_margin = sec.bottom_margin = Cm(1.5)
    st = doc.styles["Normal"]
    st.font.name = FONT; st.font.size = Pt(10)
    st.element.rPr.rFonts.set(qn("w:eastAsia"), FONT)
    for h in ("Heading 1", "Heading 2"):
        doc.styles[h].font.color.rgb = RGBColor(0, 0, 0)
        doc.styles[h].font.name = FONT

    kepala(doc)
    for f in (bagian_a, bagian_b, bagian_c, bagian_d, bagian_e, bagian_f, bagian_g, bagian_h, bagian_i, bagian_j, bagian_k):
        f(doc)
    footer(doc)
    doc.core_properties.author = "M. Davana Yudista Firdausy"
    doc.core_properties.title = "Laporan Proyek Akhir PBO - Sistem Manajemen Rental Mobil"
    doc.save(KELUARAN)
    print("Laporan tersimpan:", KELUARAN)


if __name__ == "__main__":
    main()
