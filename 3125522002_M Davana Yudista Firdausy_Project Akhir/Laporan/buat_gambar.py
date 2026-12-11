"""Membuat gambar untuk laporan: diagram kelas UML dan bukti eksekusi uji regresi.

Jalankan dari folder proyek:  python Laporan/buat_gambar.py
Bukti uji dibaca dari keluaran nyata `java -cp SourceCode/bin SourceCode.TestSistemRental`.
"""
import os
import subprocess

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyArrowPatch, Polygon, Rectangle
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "Laporan", "gambar")
os.makedirs(OUT, exist_ok=True)

# ---------------------------------------------------------------- UML
KELAS = {
    # nama: (x, y, stereotype, atribut, method)
    "RepositoriData": (3.0, 9.8, "", [], ["+ simpan(path, SistemRental)", "+ muat(path) : SistemRental"]),
    "SistemRental": (10.0, 9.8, "", ["- armada : Map<String,Kendaraan>", "- pelanggan : Map<String,Pelanggan>", "- kontrak : Map<String,KontrakSewa>"],
                     ["+ buatKontrak(...) : KontrakSewa", "+ serahkanUnit(id, odo, bbm, ...)", "+ terimaPengembalian(id, ...)", "+ catatTamu(...) : KunjunganTamu"]),
    "KasPerusahaan": (15.6, 9.8, "", ["- saldo : double", "- riwayat : List<Transaksi>"], ["+ tambahPemasukan(...)", "+ catatPengeluaran(...)"]),
    "PelacakTelemetri": (21.5, 9.8, "<<interface>>", [], ["+ getLatitude() : double", "+ getLongitude() : double", "+ isGpsAktif() : boolean"]),
    "RemoteEngineControl": (24.3, 9.8, "<<interface>>", [], ["+ matikanMesinRemote() : boolean", "+ hidupkanMesinRemote() : boolean"]),
    "BukuTamu": (1.6, 5.8, "", ["- daftar : List<KunjunganTamu>"], ["+ catatKedatangan(...)", "+ antreanAktif()"]),
    "ManajemenParkir": (5.3, 5.8, "", ["- slot : Map<String,SlotParkir>"], ["+ tempatkan(plat, zona, ...)", "+ kosongkanPlat(plat)"]),
    "KontrakSewa": (10.0, 5.8, "", ["- pelanggan : Pelanggan", "- kendaraan : Kendaraan", "- mulai, selesai : LocalDateTime", "- keluar, masuk : CatatanSerahTerima"],
                    ["+ hitungDenda(waktu) : double", "+ hitungBiayaBbm(bbm) : double", "+ bentrokDengan(...) : boolean"]),
    "Pelanggan": (14.6, 5.8, "<<abstract>>", ["- nik, nama, noHp : String", "- adaKtp, adaSimA, adaKk : boolean", "- daftarHitam : boolean"],
                  ["+ hitungSkorRisiko() : int", "+ bolehLepasKunci() : boolean"]),
    "Kendaraan": (20.6, 5.8, "<<abstract>>", ["- platNomor : String", "- odometerKm : int", "- status : Status"],
                  ["+ getDendaPerJam() : double", "+ hitungBiayaSewa(hari)", "+ hitungBiayaSewa(hari, sopir)"]),
    "KunjunganTamu": (1.6, 1.6, "", ["- keperluan : Keperluan", "- status : Status"], ["+ mulaiLayani(waktu)", "+ selesai(waktu, catatan)"]),
    "SlotParkir": (5.3, 1.6, "", ["- kode : String", "- zona : Zona (A/B/C)"], ["+ isi(plat, penghuni, ...)", "+ kosongkan()"]),
    "CatatanSerahTerima": (10.0, 1.6, "", ["- odometer : int", "- bbmPersen : int", "- catatanKondisi : String"], []),
    "PelangganPerorangan": (13.2, 1.6, "", [], ["+ hitungSkorRisiko() : int"]),
    "PelangganKorporat": (16.0, 1.6, "", ["- namaInstansi : String", "- adaSuratTugas : boolean"], ["+ hitungSkorRisiko() : int"]),
    "MobilLCGC": (18.3, 1.6, "", [], ["+ getDendaPerJam()"]),
    "MobilKeluarga": (20.3, 1.6, "", [], ["+ getDendaPerJam()"]),
    "MobilMediumSUV": (22.3, 1.6, "", [], ["+ getDendaPerJam()"]),
    "MobilMewah": (24.3, 1.6, "", [], ["+ getDendaPerJam()"]),
}

LEBAR_KAR = 0.078   # lebar satu karakter monospace (satuan data)
LEBAR_JUDUL = 0.112  # lebar satu karakter nama kelas tebal
TINGGI_BARIS = 0.24


def ukuran(nama):
    _, _, st, at, me = KELAS[nama]
    w = max([len(b) * LEBAR_KAR for b in at + me] + [len(nama) * LEBAR_JUDUL]) + 0.3
    n = 1 + (1 if st else 0) + len(at) + len(me)
    h = n * TINGGI_BARIS + 0.55
    return w, h


def kotak(ax, nama):
    x, y, st, at, me = KELAS[nama]
    w, h = ukuran(nama)
    left, top = x - w / 2, y + h / 2
    ax.add_patch(Rectangle((left, y - h / 2), w, h, facecolor="white", edgecolor="black", lw=1.1, zorder=3))
    ty = top - 0.2
    if st:
        ax.text(x, ty, st, ha="center", va="center", fontsize=7, style="italic", zorder=4)
        ty -= TINGGI_BARIS
    gaya = "italic" if st == "<<abstract>>" else "normal"
    ax.text(x, ty, nama, ha="center", va="center", fontsize=8.5, weight="bold", style=gaya, zorder=4)
    ty -= 0.2
    for bagian in (at, me):
        ax.plot([left, left + w], [ty, ty], color="black", lw=0.8, zorder=4)
        ty -= 0.15
        for b in bagian:
            ty -= TINGGI_BARIS / 2
            ax.text(left + 0.12, ty, b, ha="left", va="center", fontsize=6.8, family="monospace", zorder=4)
            ty -= TINGGI_BARIS / 2
        ty -= 0.05


def atas(n):
    x, y = KELAS[n][:2]; return y + ukuran(n)[1] / 2
def bawah(n):
    x, y = KELAS[n][:2]; return y - ukuran(n)[1] / 2
def kiri(n):
    return KELAS[n][0] - ukuran(n)[0] / 2
def kanan(n):
    return KELAS[n][0] + ukuran(n)[0] / 2


def jalur(ax, xs, ys, putus=False):
    ax.plot(xs, ys, color="black", lw=1, ls="--" if putus else "-", zorder=2, solid_joinstyle="miter")


def segitiga(ax, x, y, arah="atas"):
    s = 0.2
    if arah == "atas":
        p = [(x, y), (x - s * 0.7, y - s), (x + s * 0.7, y - s)]; pangkal = (x, y - s)
    else:  # menunjuk ke kanan
        p = [(x, y), (x - s, y + s * 0.7), (x - s, y - s * 0.7)]; pangkal = (x - s, y)
    ax.add_patch(Polygon(p, closed=True, facecolor="white", edgecolor="black", lw=1, zorder=5))
    return pangkal


def wajik(ax, x, y, isi, arah="bawah"):
    s = 0.15
    if arah == "bawah":
        p = [(x, y), (x - s * 0.7, y - s), (x, y - 2 * s), (x + s * 0.7, y - s)]; ujung = (x, y - 2 * s)
    elif arah == "kanan":
        p = [(x, y), (x + s, y + s * 0.7), (x + 2 * s, y), (x + s, y - s * 0.7)]; ujung = (x + 2 * s, y)
    ax.add_patch(Polygon(p, closed=True, facecolor="black" if isi else "white", edgecolor="black", lw=1, zorder=5))
    return ujung


def panah(ax, xs, ys):
    jalur(ax, xs[:-1] + [xs[-1]], ys[:-1] + [ys[-1]])
    ax.add_patch(FancyArrowPatch((xs[-2], ys[-2]), (xs[-1], ys[-1]), arrowstyle="-|>", mutation_scale=11,
                                 lw=0, color="black", zorder=5, shrinkA=0, shrinkB=0))


def label(ax, x, y, t, ha="left"):
    ax.text(x, y, t, fontsize=6.8, ha=ha, va="center", bbox=dict(facecolor="white", edgecolor="none", pad=0.6), zorder=6)


def pohon(ax, induk, anak_anak, putus=False):
    """Pewarisan gaya pohon: satu segitiga di induk, garis bus ke setiap anak."""
    xi = KELAS[induk][0]
    pangkal = segitiga(ax, xi, bawah(induk))
    ybus = (pangkal[1] + max(atas(a) for a in anak_anak)) / 2
    jalur(ax, [xi, xi], [pangkal[1], ybus], putus)
    xs = [KELAS[a][0] for a in anak_anak]
    jalur(ax, [min(xs + [xi]), max(xs + [xi])], [ybus, ybus], putus)
    for a in anak_anak:
        jalur(ax, [KELAS[a][0], KELAS[a][0]], [ybus, atas(a)], putus)


def buat_uml():
    fig, ax = plt.subplots(figsize=(22, 11.5), dpi=150)
    ax.set_xlim(0.2, 25.8); ax.set_ylim(0.2, 11.6)
    ax.axis("off")

    # SistemRental -> RepositoriData (asosiasi)
    y = KELAS["SistemRental"][1]
    panah(ax, [kiri("SistemRental"), kanan("RepositoriData")], [y, y])
    label(ax, (kiri("SistemRental") + kanan("RepositoriData")) / 2, y + 0.18, "disimpan dan dimuat oleh", ha="center")
    # KasPerusahaan komposisi
    ujung = wajik(ax, kanan("SistemRental"), y, True, "kanan")
    jalur(ax, [ujung[0], kiri("KasPerusahaan")], [y, y])
    label(ax, kiri("KasPerusahaan") - 0.1, y + 0.18, "1", ha="right")

    # dari bawah SistemRental ke baris kedua
    yb = bawah("SistemRental")
    rute = [("BukuTamu", 8.9, True, 8.0, "1"), ("ManajemenParkir", 9.45, True, 7.7, "1"),
            ("KontrakSewa", 10.0, False, None, "0..*"), ("Pelanggan", 10.55, False, 7.7, "0..*"),
            ("Kendaraan", 11.1, False, 8.0, "0..*")]
    for nama, xa, isi, ytengah, kard in rute:
        u = wajik(ax, xa, yb, isi)
        xt = KELAS[nama][0]
        if ytengah is None:
            jalur(ax, [xa, xa], [u[1], atas(nama)])
        else:
            jalur(ax, [xa, xa, xt, xt], [u[1], ytengah, ytengah, atas(nama)])
        label(ax, xt + 0.08, atas(nama) + 0.2, kard)

    # komposisi / agregasi baris kedua ke ketiga
    for induk, anak, isi, kard in (("BukuTamu", "KunjunganTamu", False, "0..*"), ("ManajemenParkir", "SlotParkir", True, "1..*"),
                                   ("KontrakSewa", "CatatanSerahTerima", True, "0..2")):
        x = KELAS[induk][0]
        u = wajik(ax, x, bawah(induk), isi)
        jalur(ax, [x, x], [u[1], atas(anak)])
        label(ax, x + 0.08, atas(anak) + 0.2, kard)

    # asosiasi kontrak -> pelanggan, kontrak -> kendaraan
    y1 = KELAS["KontrakSewa"][1] + 0.5
    panah(ax, [kanan("KontrakSewa"), kiri("Pelanggan")], [y1, y1])
    label(ax, (kanan("KontrakSewa") + kiri("Pelanggan")) / 2, y1 + 0.18, "penyewa  1", ha="center")
    y2 = bawah("Pelanggan") - 0.35
    xk = kanan("KontrakSewa")
    xe = kiri("Kendaraan") + 0.4
    panah(ax, [xk, xk + 0.35, xk + 0.35, xe, xe], [KELAS["KontrakSewa"][1] - 0.6, KELAS["KontrakSewa"][1] - 0.6, y2, y2, bawah("Kendaraan")])
    label(ax, (xk + xe) / 2 + 1.0, y2 + 0.18, "unit  1", ha="center")

    pohon(ax, "Pelanggan", ["PelangganPerorangan", "PelangganKorporat"])
    pohon(ax, "Kendaraan", ["MobilLCGC", "MobilKeluarga", "MobilMediumSUV", "MobilMewah"])

    # realisasi interface
    for iface, dx in (("PelacakTelemetri", 0.5), ("RemoteEngineControl", 1.2)):
        xs = KELAS["Kendaraan"][0] + dx
        xi = KELAS[iface][0]
        pangkal = segitiga(ax, xi, bawah(iface))
        ym = (atas("Kendaraan") + pangkal[1]) / 2 - (0.0 if dx < 1 else 0.25)
        jalur(ax, [xs, xs, xi, xi], [atas("Kendaraan"), ym, ym, pangkal[1]], putus=True)

    for nama in KELAS:
        kotak(ax, nama)

    ax.text(0.3, 11.45, "Keterangan:  segitiga garis penuh = pewarisan   segitiga garis putus = implementasi interface   "
            "wajik hitam = komposisi   wajik putih = agregasi   panah = asosiasi", fontsize=8.5, va="center")
    fig.savefig(os.path.join(OUT, "uml_class_diagram.png"), bbox_inches="tight", facecolor="white")
    plt.close(fig)


# ---------------------------------------------------------------- bukti uji
def buat_bukti_uji():
    hasil = subprocess.run(["java", "-cp", os.path.join(ROOT, "SourceCode", "bin"), "SourceCode.TestSistemRental"],
                           capture_output=True, text=True, cwd=ROOT, check=True).stdout.rstrip().splitlines()
    baris = ["PS> java -cp SourceCode\\bin SourceCode.TestSistemRental"] + hasil
    try:
        font = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 17)
    except OSError:
        font = ImageFont.load_default()
    tinggi = 26
    img = Image.new("RGB", (900, 30 + tinggi * len(baris)), (12, 12, 12))
    d = ImageDraw.Draw(img)
    for i, t in enumerate(baris):
        warna = (230, 230, 230)
        if t.startswith("LULUS"):
            d.text((18, 15 + i * tinggi), "LULUS", font=font, fill=(110, 200, 120))
            d.text((18 + font.getlength("LULUS"), 15 + i * tinggi), t[5:], font=font, fill=warna)
            continue
        if t.startswith("PS>"):
            warna = (240, 220, 120)
        d.text((18, 15 + i * tinggi), t, font=font, fill=warna)
    img.save(os.path.join(OUT, "bukti_uji_regresi.png"))


if __name__ == "__main__":
    buat_uml()
    buat_bukti_uji()
    print("Gambar tersimpan di", OUT)
