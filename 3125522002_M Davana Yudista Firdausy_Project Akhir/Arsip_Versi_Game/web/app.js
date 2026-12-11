// FLEETSUMENEP TYCOON - WEB GAME SIMULATION LOGIC (APP.JS)

let gameState = null;
let activeCrisisPlat = null;
let activeCrisisKey = null;
let pendingConfirmCallback = null;
let orderFilter = 'SEMUA';
let fleetFilter = 'SEMUA';
let activeTabName = 'pesanan';

const lastTabSignatures = {
    pesanan: null,
    jadwal: null,
    armada: null,
    usaha: null
};

const lastHudState = {
    garageName: null,
    cash: null,
    clock: null,
    ratingText: null,
    ratingLow: null,
    eventKey: null,
    totalArmada: null,
    onRoad: null,
    kapasitas: null,
    supir: null,
    pendingCount: null,
    speed: null
};

function getTabSignature(tabName, data) {
    if (!data) return '';
    if (tabName === 'pesanan') {
        return JSON.stringify({ f: orderFilter, p: data.pesanan || [], a: data.armada || [] });
    }
    if (tabName === 'jadwal') {
        return JSON.stringify({ h: data.waktu ? data.waktu.hari : 1, a: data.armada || [], s: data.sesiSewa || [] });
    }
    if (tabName === 'armada') {
        return JSON.stringify({ f: fleetFilter, a: data.armada || [] });
    }
    if (tabName === 'usaha') {
        return JSON.stringify({
            f: { cv: data.cv, asos: data.asos, mech: data.mech, wash: data.wash, iklan: data.iklan },
            st: data.statistik || null,
            tx: data.transaksi || []
        });
    }
    return '';
}

const animTimers = {};
function renderTabIfNeeded(tabName, data, force, animate) {
    if (!data) return;
    if (animate) {
        // Bars and meters grow in only when a view is first shown, not on every tick
        const section = document.getElementById('tab-' + tabName);
        if (section) {
            section.classList.add('anim');
            clearTimeout(animTimers[tabName]);
            animTimers[tabName] = setTimeout(() => section.classList.remove('anim'), 700);
        }
    }
    if (tabName === 'pesanan') {
        const sig = getTabSignature('pesanan', data);
        if (force || sig !== lastTabSignatures.pesanan) {
            lastTabSignatures.pesanan = sig;
            renderOrders(data.pesanan || [], data.armada || []);
        }
    } else if (tabName === 'jadwal') {
        const sig = getTabSignature('jadwal', data);
        if (force || sig !== lastTabSignatures.jadwal) {
            lastTabSignatures.jadwal = sig;
            renderGantt(data.armada || [], data.sesiSewa || [], data.waktu);
        }
    } else if (tabName === 'armada') {
        const sig = getTabSignature('armada', data);
        if (force || sig !== lastTabSignatures.armada) {
            lastTabSignatures.armada = sig;
            renderFleet(data.armada || []);
        }
    } else if (tabName === 'usaha') {
        const sig = getTabSignature('usaha', data);
        if (force || sig !== lastTabSignatures.usaha) {
            lastTabSignatures.usaha = sig;
            renderUsahaFacilities(data);
            renderStatistikUsaha(data.statistik);
            renderTransactions(data.transaksi || []);
        }
    }
}

function updateFilterPillUI(barId, activeValue) {
    const bar = document.getElementById(barId);
    if (!bar) return;
    bar.querySelectorAll('.filter-pill').forEach(btn => {
        btn.classList.toggle('active', btn.getAttribute('data-filter') === activeValue);
    });
}

function setOrderFilter(filter) {
    orderFilter = filter || 'SEMUA';
    updateFilterPillUI('order-filter-bar', orderFilter);
    if (gameState) {
        renderTabIfNeeded('pesanan', gameState, false);
    }
}

function setFleetFilter(filter) {
    fleetFilter = filter || 'SEMUA';
    updateFilterPillUI('fleet-filter-bar', fleetFilter);
    if (gameState) {
        renderTabIfNeeded('armada', gameState, false);
    }
}

function showConfirmModal(title, message, onConfirm) {
    const modal = document.getElementById('modal-confirm');
    const titleEl = document.getElementById('confirm-modal-title');
    const msgEl = document.getElementById('confirm-modal-message');
    const okBtn = document.getElementById('confirm-modal-ok');
    const cancelBtn = document.getElementById('confirm-modal-cancel');

    if (!modal || !titleEl || !msgEl || !okBtn || !cancelBtn) return;

    titleEl.textContent = title || 'Konfirmasi Tindakan';
    msgEl.textContent = message || '';
    pendingConfirmCallback = typeof onConfirm === 'function' ? onConfirm : null;

    okBtn.onclick = () => {
        const cb = pendingConfirmCallback;
        closeConfirmModal();
        if (cb) cb();
    };
    cancelBtn.onclick = closeConfirmModal;
    modal.style.display = 'flex';
}

function closeConfirmModal() {
    const modal = document.getElementById('modal-confirm');
    if (modal) modal.style.display = 'none';
    pendingConfirmCallback = null;
}

function formatRupiah(num) {
    return 'Rp ' + Math.round(Number(num) || 0).toLocaleString('id-ID');
}

// ==========================================================
// UI HELPERS (icons, labels)
// ==========================================================
function icon(name, extraClass) {
    return `<svg class="i${extraClass ? ' ' + extraClass : ''}"><use href="#i-${name}" xlink:href="#i-${name}"/></svg>`;
}

const KATEGORI_LABEL = {
    LCGC: 'LCGC',
    KELUARGA: 'Keluarga',
    MEDIUM_SUV: 'Medium SUV',
    MEWAH_VIP: 'Mewah VIP'
};
function labelKategori(k) {
    return KATEGORI_LABEL[k] || k || '-';
}

const STATUS_LABEL = { SIAP: 'Siap', DISEWA: 'Disewa', SERVIS: 'Servis', HILANG: 'Hilang' };
const STATUS_DOT = { SIAP: 'ok', DISEWA: 'info', SERVIS: 'warn', HILANG: 'danger' };

function riskInfo(tingkat) {
    if (tingkat === 'BAHAYA_TINGGI') return { cls: 'is-danger', dot: 'danger', label: 'Risiko tinggi' };
    if (tingkat === 'SEDANG_WASPADA') return { cls: 'is-warn', dot: 'warn', label: 'Perlu waspada' };
    return { cls: '', dot: 'ok', label: 'Aman' };
}

function jam2(n) {
    return String(n).padStart(2, '0') + ':00';
}

function chip(dotClass, text) {
    return `<span class="chip"><i class="dot ${dotClass}"></i>${text}</span>`;
}

// Cash figure tweens from the old value to the new one
let cashShown = null;
let cashAnimFrame = null;
let cashFlashTimer = null;
function tweenCash(target) {
    const el = document.getElementById('hud-cash-val');
    if (!el) return;
    if (cashShown === null) {
        cashShown = target;
        el.textContent = formatRupiah(target);
        return;
    }
    if (target === cashShown) return;
    const from = cashShown;
    const diff = target - from;
    const start = performance.now();
    const dur = 480;
    if (cashAnimFrame) cancelAnimationFrame(cashAnimFrame);
    el.classList.remove('is-up', 'is-down');
    el.classList.add(diff > 0 ? 'is-up' : 'is-down');
    clearTimeout(cashFlashTimer);
    cashFlashTimer = setTimeout(() => el.classList.remove('is-up', 'is-down'), 900);
    const step = (now) => {
        const t = Math.min(1, (now - start) / dur);
        const e = 1 - Math.pow(1 - t, 3);
        el.textContent = formatRupiah(from + diff * e);
        if (t < 1) cashAnimFrame = requestAnimationFrame(step);
    };
    cashShown = target;
    cashAnimFrame = requestAnimationFrame(step);
}

let toastTimer = null;
function showToastAlert(msg, isSuccess) {
    const toast = document.getElementById('toast-box');
    toast.textContent = msg;
    toast.className = isSuccess ? 'toast-success' : 'toast-error';
    toast.style.display = 'none';
    void toast.offsetWidth; // restart entrance animation
    toast.style.display = 'block';
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { toast.style.display = 'none'; }, 4000);
}

// Navigation Tabs
function switchNavTab(tabName) {
    activeTabName = tabName || 'pesanan';
    document.querySelectorAll('.tab-content').forEach(el => el.classList.remove('active'));
    document.querySelectorAll('.dock-btn').forEach(el => el.classList.remove('active'));

    const tab = document.getElementById('tab-' + activeTabName);
    const btn = document.getElementById('dock-btn-' + activeTabName);
    if (tab) tab.classList.add('active');
    if (btn) btn.classList.add('active');

    if (gameState) {
        renderTabIfNeeded(activeTabName, gameState, true, true);
    }
}

// In-Game Simulation Speed
function setSimSpeed(spd) {
    lastHudState.speed = spd;
    document.querySelectorAll('.btn-speed').forEach(b => b.classList.remove('active'));
    if (spd === 0) document.getElementById('spd-pause').classList.add('active');
    else if (spd === 0.5) document.getElementById('spd-half').classList.add('active');
    else if (spd === 1) document.getElementById('spd-1x').classList.add('active');
    else if (spd === 2) document.getElementById('spd-2x').classList.add('active');
    else if (spd === 4) document.getElementById('spd-4x').classList.add('active');

    if (window.javaBridge && typeof window.javaBridge.setKecepatan === 'function') {
        window.javaBridge.setKecepatan(spd);
    }
}

let firstStateRendered = false;

function updateOrderBadge(count) {
    const badge = document.getElementById('dock-badge-order');
    if (!badge) return;
    badge.textContent = count;
    badge.classList.toggle('is-empty', count === 0);
    badge.classList.toggle('is-hot', count >= 8);
}

// Callback Global dari Backend Java
function updateGameState(data) {
    if (!data) return;
    gameState = data;

    // 1. HUD & Metrics (update DOM only when values change)
    const garageName = data.namaGarasi || 'Garasi Magang Sumenep';
    if (garageName !== lastHudState.garageName) {
        lastHudState.garageName = garageName;
        const el = document.getElementById('hud-garage-name');
        if (el) el.textContent = garageName;
    }

    const cashText = formatRupiah(data.saldo);
    if (cashText !== lastHudState.cash) {
        lastHudState.cash = cashText;
        tweenCash(Math.round(Number(data.saldo) || 0));
    }

    if (data.waktu) {
        const clockText = `${data.waktu.waktuString}`;
        if (clockText !== lastHudState.clock) {
            lastHudState.clock = clockText;
            const el = document.getElementById('hud-clock-val');
            if (el) el.textContent = clockText;
        }

        const activeSpeed = data.waktu.isPaused ? 0 : Number(data.waktu.kecepatan);
        if (activeSpeed !== lastHudState.speed) {
            lastHudState.speed = activeSpeed;
            const speedMap = { 0: 'spd-pause', 0.5: 'spd-half', 1: 'spd-1x', 2: 'spd-2x', 4: 'spd-4x' };
            document.querySelectorAll('.btn-speed').forEach(b => b.classList.remove('active'));
            const spdId = speedMap[activeSpeed];
            if (spdId) {
                const spdBtn = document.getElementById(spdId);
                if (spdBtn) spdBtn.classList.add('active');
            }
        }
    }

    const ratingVal = (typeof data.ratingGarasi === 'number' && !isNaN(data.ratingGarasi)) ? data.ratingGarasi : 4.5;
    const ratingLow = ratingVal < 4.0;
    const ratingText = `${ratingVal.toFixed(1)} · ${ratingLow ? 'Layanan perlu dibenahi' : 'Rental terpercaya'}`;
    if (ratingText !== lastHudState.ratingText || ratingLow !== lastHudState.ratingLow) {
        lastHudState.ratingText = ratingText;
        lastHudState.ratingLow = ratingLow;
        const ratingEl = document.getElementById('hud-rating-badge');
        const ratingTextEl = document.getElementById('hud-rating-text');
        if (ratingTextEl) ratingTextEl.textContent = ratingText;
        if (ratingEl) ratingEl.classList.toggle('is-low', ratingLow);
    }

    // Event Banner
    const hasEvent = data.sisaEvent > 0 && data.event && data.event !== 'NORMAL';
    const eventKey = hasEvent ? `${data.event}|${data.eventJudul}|${data.sisaEvent}` : 'NONE';
    if (eventKey !== lastHudState.eventKey) {
        lastHudState.eventKey = eventKey;
        const eventBanner = document.getElementById('hud-event-banner');
        if (eventBanner) {
            if (hasEvent) {
                eventBanner.style.display = 'flex';
                eventBanner.innerHTML = `
                    <div class="event-left">
                        <i class="dot ok"></i>
                        <span><strong>${data.eventJudul}</strong> · tarif dan jumlah pesanan ikut naik selama musim ini</span>
                    </div>
                    <span class="event-days">sisa ${data.sisaEvent} hari</span>
                `;
            } else {
                eventBanner.style.display = 'none';
            }
        }
    }

    // 2. Stat row & dock order badge
    const armadaList = data.armada || [];
    const onRoadCount = armadaList.filter(c => c.status === 'DISEWA').length;
    const siapCount = armadaList.filter(c => c.status === 'SIAP').length;
    const servisCount = armadaList.filter(c => c.status === 'SERVIS' || c.status === 'HILANG').length;
    const totalUnit = Number(data.totalArmada) || armadaList.length;
    const kapasitas = Number(data.kapasitas) || 0;

    const statKey = [totalUnit, onRoadCount, siapCount, servisCount, kapasitas, data.jumlahSupir].join('|');
    if (statKey !== lastHudState.totalArmada) {
        lastHudState.totalArmada = statKey;
        const setHtml = (id, html) => { const el = document.getElementById(id); if (el) el.innerHTML = html; };
        setHtml('stat-total-armada', `${totalUnit}<span class="unit">unit</span>`);
        setHtml('stat-total-sub', `Siap ${siapCount} · Servis atau hilang ${servisCount}`);
        setHtml('stat-onroad', `${onRoadCount}<span class="unit">unit</span>`);
        const pct = totalUnit > 0 ? Math.round((onRoadCount / totalUnit) * 100) : 0;
        setHtml('stat-onroad-sub', `${pct}% armada sedang di jalan`);
        setHtml('stat-kapasitas', `${kapasitas}<span class="unit">bay</span>`);
        setHtml('stat-kapasitas-sub', `${totalUnit} terisi · ${Math.max(0, kapasitas - totalUnit)} kosong`);
        setHtml('stat-supir', `${data.jumlahSupir}<span class="unit">orang</span>`);
    }

    const pendingCount = (data.pesanan || []).filter(o => o.status === 'PENDING').length;
    if (pendingCount !== lastHudState.pendingCount) {
        lastHudState.pendingCount = pendingCount;
        updateOrderBadge(pendingCount);
    }

    // 3. Render only the active tab when its data signature has changed
    renderTabIfNeeded(activeTabName, data, false, !firstStateRendered);
    firstStateRendered = true;

    // 4. Check Emergency Crisis
    checkEmergencyCrisis(data.krisis);
}

function getTierLevel(kategori) {
    if (!kategori) return 0;
    const k = kategori.toUpperCase();
    if (k === 'LCGC') return 0;
    if (k === 'KELUARGA') return 1;
    if (k === 'MEDIUM_SUV') return 2;
    if (k === 'MEWAH_VIP') return 3;
    return 1;
}

// Render Tab 1: Orders Queue
const seenOrderIds = new Set();
let ordersSeenOnce = false;

function renderOrders(orders, armada) {
    const container = document.getElementById('order-list-container');
    const pendingOrders = orders.filter(o => o.status === 'PENDING');

    updateFilterPillUI('order-filter-bar', orderFilter);

    const filteredOrders = pendingOrders.filter(o => {
        if (orderFilter === 'AMAN') {
            return o.tingkatBahaya !== 'BAHAYA_TINGGI' && o.tingkatBahaya !== 'SEDANG_WASPADA';
        }
        if (orderFilter === 'WASPADA') {
            return o.tingkatBahaya === 'SEDANG_WASPADA' || o.tingkatBahaya === 'BAHAYA_TINGGI';
        }
        if (orderFilter === 'INSTANSI') {
            return Boolean(o.instansi);
        }
        return true;
    });

    updateOrderBadge(pendingOrders.length);
    document.getElementById('order-queue-count').textContent = orderFilter === 'SEMUA'
        ? `${pendingOrders.length} calon penyewa menunggu`
        : `${filteredOrders.length} dari ${pendingOrders.length} calon penyewa`;

    if (pendingOrders.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                ${icon('inbox')}
                <p class="empty-state-title">Belum ada pesanan</p>
                <p class="empty-state-desc">Jalankan waktu simulasi, calon penyewa akan datang sendiri</p>
            </div>
        `;
        return;
    }

    if (filteredOrders.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <p class="empty-state-title">Tidak ada pesanan di filter ini</p>
                <p class="empty-state-desc">Pilih filter Semua untuk melihat seluruh antrean</p>
            </div>
        `;
        return;
    }

    const asosAktif = Boolean(gameState && gameState.asos);
    container.innerHTML = '';
    filteredOrders.forEach(o => {
        const card = document.createElement('div');
        const risk = riskInfo(o.tingkatBahaya);
        const skor = Math.max(0, Math.min(100, Number(o.skorRisiko) || 0));
        const isNew = ordersSeenOnce && !seenOrderIds.has(o.id);
        seenOrderIds.add(o.id);

        card.className = `order-card${isNew ? ' is-new' : ''}`;

        // Risk signals: positive first, then the ones that raise risk
        const signals = [
            chip(o.dokumenLengkap ? 'ok' : 'danger', o.dokumenLengkap ? 'KTP dan KK lengkap' : 'Hanya KTP'),
            chip(o.nomorLama ? 'ok' : 'warn', o.nomorLama ? 'Nomor HP lama' : 'Nomor HP baru'),
            chip(o.transfer ? 'ok' : 'warn', o.transfer ? 'DP via transfer' : 'Bayar tunai'),
            chip(o.luarKota ? 'warn' : 'ok', o.luarKota ? 'Ke luar kota' : 'Dalam kota')
        ];
        if (o.instansi) signals.push(chip('ok', 'Instansi resmi'));
        if (asosAktif) {
            signals.push(chip(o.blacklist ? 'danger' : 'ok', o.blacklist ? 'Masuk daftar hitam' : 'Bersih di asosiasi'));
        } else {
            signals.push(`<span class="chip is-locked">${icon('shield')}Daftar hitam terkunci</span>`);
        }
        if (o.jaminan) signals.push(chip('ok', 'Jaminan ditahan'));
        if (o.sopir) signals.push(chip('ok', 'Dengan supir'));

        card.innerHTML = `
            <div class="order-main">
                <div class="order-renter">${o.nama}</div>
                <div class="order-purpose">${o.keperluan}</div>
                <div class="order-meta">
                    <span>Kelas <strong>${labelKategori(o.kategori)}</strong></span>
                    <span>Durasi <strong>${o.durasiJam} jam</strong></span>
                    <span>Mulai <strong>Hari ${o.hariMulai}, ${jam2(o.jamMulai)}</strong></span>
                </div>
            </div>

            <div class="risk-meter ${risk.cls}">
                <div class="risk-meter-top">
                    <span class="risk-meter-label">Skor risiko</span>
                    <span class="risk-meter-val">${skor}<small>%</small></span>
                </div>
                <div class="risk-track"><div class="risk-fill" style="width:${Math.max(skor, 2)}%"></div></div>
                <div class="risk-level"><i class="dot ${risk.dot}"></i>${risk.label}</div>
            </div>

            <div class="risk-tags">${signals.join('')}</div>

            <div class="order-actions">
                <button class="btn-action btn-accept" onclick="openPickCarModal(${o.id})">
                    ${icon('check')}Terima
                </button>
                ${!o.jaminan ? `<button class="btn-action btn-mitigate" onclick="actionMintaJaminan(${o.id})">${icon('shield')}Minta jaminan <span class="effect">−40%</span></button>` : ''}
                ${!o.sopir ? `<button class="btn-action btn-mitigate" onclick="actionTawarkanSopir(${o.id})">${icon('user')}Tawarkan supir <span class="effect">0%</span></button>` : ''}
                <span class="spacer"></span>
                <button class="btn-action btn-reject" onclick="actionTolakPesanan(${o.id})">Tolak</button>
            </div>
        `;
        container.appendChild(card);
    });
    ordersSeenOnce = true;
}

// ==========================================================
// TAPLOKA "PILIH UNIT" BOTTOM SHEET MODAL DISPATCH LOGIC
// ==========================================================
function getCarVectorSvg(kategori, color) {
    const c = color || '#059669';
    return `
        <svg class="car-thumb-svg" viewBox="0 0 64 40" fill="none" xmlns="http://www.w3.org/2000/svg">
            <rect x="8" y="16" width="48" height="15" rx="4" fill="${c}" />
            <path d="M16 16 L22 7 L42 7 L48 16 Z" fill="${c}" opacity="0.9" />
            <rect x="23" y="9" width="8" height="6" rx="1.5" fill="#eef1ee" />
            <rect x="33" y="9" width="8" height="6" rx="1.5" fill="#eef1ee" />
            <circle cx="18" cy="31" r="5" fill="#1b1d1c" />
            <circle cx="18" cy="31" r="2" fill="#a3aaa6" />
            <circle cx="46" cy="31" r="5" fill="#1b1d1c" />
            <circle cx="46" cy="31" r="2" fill="#a3aaa6" />
        </svg>
    `;
}

function openPickCarModal(orderId) {
    if (!gameState || !gameState.pesanan) return;
    const o = gameState.pesanan.find(x => x.id === orderId);
    if (!o) return;

    const modal = document.getElementById('sheet-pick-car');
    const contextChip = document.getElementById('sheet-order-context');
    const listContainer = document.getElementById('sheet-cars-list');

    contextChip.innerHTML = `
        <span>Penyewa <strong>${o.nama}</strong></span>
        <span>Kelas <strong>${labelKategori(o.kategori)}</strong></span>
        <span>Durasi <strong>${o.durasiJam} jam</strong></span>
        <span>Mulai <strong>Hari ${o.hariMulai}, ${jam2(o.jamMulai)}</strong></span>
    `;

    const currentDay = gameState.waktu ? gameState.waktu.hari : 1;
    const currentHour = gameState.waktu ? gameState.waktu.jam : 0;
    const currentAbsoluteHour = (currentDay - 1) * 24 + currentHour;

    // View spans 7 days (168 hours) starting from current day
    const s0 = (currentDay - 1) * 24;
    const SPAN_HOURS = 168;

    // Target order window
    const reqStart = (o.hariMulai - 1) * 24 + o.jamMulai;
    const washBuffer = gameState.wash ? 0 : 6; // Car wash in-house = 0 buffer
    const reqEnd = reqStart + o.durasiJam + washBuffer;

    const wantLeft = Math.max(0, ((reqStart - s0) / SPAN_HOURS) * 100);
    const wantWidth = Math.max(2.5, ((reqEnd - reqStart) / SPAN_HOURS) * 100);

    const orderTier = getTierLevel(o.kategori);

    listContainer.innerHTML = '';

    (gameState.armada || []).forEach(car => {
        const carTier = getTierLevel(car.kategori);
        const isUpgradeGratis = carTier > orderTier;
        const isTierTooLow = carTier < orderTier;

        // Collision Check: Find active bookings for this car
        const carBookings = (gameState.sesiSewa || []).filter(b => b.plat === car.plat && !b.selesai && !b.kabur);
        
        let hasClash = false;
        carBookings.forEach(b => {
            const bStart = (b.hariMulai - 1) * 24 + b.jamMulai;
            const bEnd = bStart + b.durasiJam + washBuffer;
            if (reqStart < bEnd && bStart < reqEnd) {
                hasClash = true;
            }
        });

        // Current status check
        if (car.status === 'DISEWA' && reqStart <= currentAbsoluteHour) {
            hasClash = true;
        }

        const isUnavailable = car.status === 'HILANG' || car.status === 'SERVIS' || car.kondisiMesin < 40 || isTierTooLow || hasClash;
        const isOk = !isUnavailable;

        // Render solid booking blocks on mini track
        let bookingBlocksHtml = '';
        carBookings.forEach(b => {
            const bStart = (b.hariMulai - 1) * 24 + b.jamMulai;
            const bEnd = bStart + b.durasiJam;
            if (bEnd <= s0 || bStart >= s0 + SPAN_HOURS) return;

            const a = Math.max(bStart, s0);
            const z = Math.min(bEnd, s0 + SPAN_HOURS);
            const leftPct = ((a - s0) / SPAN_HOURS) * 100;
            const widthPct = Math.max(2, ((z - a) / SPAN_HOURS) * 100);

            bookingBlocksHtml += `
                <div class="track-blk solid" style="left:${leftPct}%; width:${widthPct}%;">
                    ${b.penyewa}
                </div>
            `;
        });

        // Render requested slot (dashed rectangular outline)
        const wantDashedHtml = `
            <div class="track-blk want ${hasClash ? 'clash' : ''}" style="left:${wantLeft}%; width:${wantWidth}%;">
                ${hasClash ? 'Bentrok' : 'Diminta'}
            </div>
        `;

        const row = document.createElement('div');
        row.className = `car-pick-opt ${isOk ? 'clickable' : 'dis'}`;

        let stateText = 'Kosong';
        if (car.status === 'HILANG') stateText = 'Unit hilang';
        else if (car.status === 'SERVIS') stateText = 'Sedang servis';
        else if (car.kondisiMesin < 40) stateText = 'Wajib servis';
        else if (isTierTooLow) stateText = `Kelas di bawah permintaan`;
        else if (hasClash) stateText = 'Bentrok jadwal';
        const statusBadgeHtml = `<span class="state ${isOk ? '' : 'is-bad'}"><i class="dot ${isOk ? 'ok' : 'danger'}"></i>${stateText}</span>`;

        const dayLabels = [];
        for (let d = 0; d < 7; d++) dayLabels.push(`<span>H${currentDay + d}</span>`);

        row.innerHTML = `
            <div class="car-thumb-box">
                ${getCarVectorSvg(car.kategori, isOk ? '#143d2e' : '#a3aaa6')}
            </div>
            <div class="car-pick-info">
                <div class="car-pick-header">
                    <span class="badge-plate">${car.plat}</span>
                    <span class="car-pick-title">${car.merk}</span>
                    ${isUpgradeGratis ? `<span class="badge-upgrade">Upgrade gratis</span>` : ''}
                </div>
                <div class="car-pick-sub">
                    ${statusBadgeHtml}
                    <span>Kondisi ${Math.round(car.kondisiMesin)}%</span>
                    <span>${formatRupiah(car.tarifHarian)}/hari</span>
                    ${car.isBekas ? '<span>Bekas</span>' : ''}
                </div>
                <div class="mini-track">
                    ${bookingBlocksHtml}
                    ${wantDashedHtml}
                </div>
                <div class="mini-track-days">${dayLabels.join('')}</div>
            </div>
        `;

        if (isOk) {
            row.onclick = () => confirmDispatchCar(o.id, car.plat);
        }

        listContainer.appendChild(row);
    });

    modal.classList.add('on');
}

function closePickCarModal() {
    const modal = document.getElementById('sheet-pick-car');
    if (modal) modal.classList.remove('on');
}

function confirmDispatchCar(orderId, plat) {
    if (window.javaBridge) {
        if (typeof window.javaBridge.konfirmasiSewa === 'function') {
            window.javaBridge.konfirmasiSewa(orderId, plat);
        } else if (typeof window.javaBridge.terimaPesanan === 'function') {
            window.javaBridge.terimaPesanan(orderId, plat);
        }
    }
    closePickCarModal();
}

function actionMintaJaminan(orderId) {
    if (window.javaBridge) window.javaBridge.mintaJaminan(orderId);
}

function actionTawarkanSopir(orderId) {
    if (window.javaBridge) window.javaBridge.tawarkanSopir(orderId);
}

function actionTolakPesanan(orderId) {
    if (window.javaBridge) window.javaBridge.tolakPesanan(orderId);
}

// Render Tab 2: 7-Day Gantt Timeline
function renderGantt(armada, sesiSewa, waktu) {
    const grid = document.getElementById('gantt-grid-container');
    if (!grid) return;

    const currentDay = waktu ? waktu.hari : 1;
    const startDay = currentDay;
    const endDay = currentDay + 6;
    const chunks = [];

    const NAMA_HARI = ['Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu', 'Minggu'];
    const namaHari = (d) => NAMA_HARI[(d - 1) % 7];

    // Header row (sliding window: today .. today + 6)
    chunks.push(`<div class="gantt-col-header is-first"><span>Unit</span></div>`);
    for (let d = startDay; d <= endDay; d++) {
        const isToday = (d === currentDay);
        chunks.push(`
            <div class="gantt-col-header${isToday ? ' is-today' : ''}">
                <strong>Hari ${d}</strong>
                <span>${isToday ? 'Hari ini' : namaHari(d)}</span>
            </div>
        `);
    }

    if (armada.length === 0) {
        chunks.push(`<div class="empty-inline" style="grid-column:1/-1">Belum ada armada terdaftar</div>`);
        grid.innerHTML = chunks.join('');
        return;
    }

    const cellClass = (d) => `gantt-block-cell${d === currentDay ? ' is-today' : ''}`;

    armada.forEach(car => {
        chunks.push(`
            <div class="gantt-car-cell">
                <span class="plate">${car.plat}</span>
                <span class="car-name">${car.merk} · ${labelKategori(car.kategori)}</span>
            </div>
        `);

        // Status bars (servis / hilang) span the whole visible week
        if (car.status === 'HILANG' || car.status === 'SERVIS') {
            const isHilang = car.status === 'HILANG';
            chunks.push(`
                <div class="${cellClass(startDay)}" style="grid-column: span 7;">
                    <div class="gantt-bar ${isHilang ? 'is-hilang' : 'is-servis'}">
                        <span class="bar-title">${isHilang ? 'Unit hilang' : 'Sedang servis'}</span>
                        <span class="bar-sub">${isHilang ? 'Tidak bisa disewakan sampai ditemukan' : 'Kembali siap setelah servis selesai'}</span>
                    </div>
                </div>
            `);
            return;
        }

        // Rentals: one continuous bar per session
        let d = startDay;
        while (d <= endDay) {
            const s = sesiSewa.find(x => x.plat === car.plat && !x.selesai && !x.kabur && d >= x.hariMulai && d <= x.hariSelesai);
            if (s) {
                const last = Math.min(s.hariSelesai, endDay);
                const span = last - d + 1;
                const startLabel = s.hariMulai >= startDay ? `Hari ${s.hariMulai}, ${jam2(s.jamMulai || 0)}` : `sejak Hari ${s.hariMulai}`;
                chunks.push(`
                    <div class="${cellClass(d)}" style="grid-column: span ${span};" title="Disewa ${s.penyewa}, ${s.durasiJam} jam">
                        <div class="gantt-bar">
                            <span class="bar-title">${s.penyewa}</span>
                            <span class="bar-sub">${s.durasiJam} jam · ${startLabel}</span>
                        </div>
                    </div>
                `);
                d = last + 1;
            } else {
                chunks.push(`<div class="${cellClass(d)}"></div>`);
                d++;
            }
        }
    });

    grid.innerHTML = chunks.join('');
}

// Render Tab 3: Fleet Cards
function renderFleet(armada) {
    const container = document.getElementById('fleet-list-container');
    container.innerHTML = '';

    updateFilterPillUI('fleet-filter-bar', fleetFilter);

    const filteredArmada = armada.filter(car => {
        if (fleetFilter === 'SIAP') return car.status === 'SIAP';
        if (fleetFilter === 'DISEWA') return car.status === 'DISEWA';
        if (fleetFilter === 'SERVIS_HILANG') return car.status === 'SERVIS' || car.status === 'HILANG';
        return true;
    });

    if (filteredArmada.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <p class="empty-state-title">Tidak ada unit di filter ini</p>
                <p class="empty-state-desc">Pilih filter Semua untuk melihat seluruh armada</p>
            </div>
        `;
        return;
    }

    const canSellFleet = armada.length > 1;

    filteredArmada.forEach(car => {
        const card = document.createElement('div');
        card.className = 'fleet-card';

        const hasGps = car.gpsInstalled === true || car.isGPS === true;
        const isCutoff = Boolean(car.isCutoff || car.mesinTerputus);
        const latStr = typeof car.lat === 'number' ? car.lat.toFixed(4) : '-';
        const lngStr = typeof car.lng === 'number' ? car.lng.toFixed(4) : '-';
        const canSellUnit = car.status === 'SIAP' && canSellFleet;
        const estimasiJual = Math.round((car.hargaBeli || 0) * ((car.kondisiMesin || 0) / 100) * 0.70);

        const kondisi = Number(car.kondisiMesin) || 0;
        const meterClass = kondisi < 40 ? 'is-critical' : (kondisi < 60 ? 'is-low' : '');

        const gpsTelemetryHtml = hasGps
            ? `<div class="gps-telemetry-box ${isCutoff ? 'cutoff' : ''}">
                   <span class="coords">${icon('pin')} ${latStr}, ${lngStr}</span>
                   <span class="state"><i class="dot ${isCutoff ? 'danger' : 'ok'}"></i>${isCutoff ? 'Mesin diputus' : 'Relai aktif'}</span>
               </div>`
            : '';

        card.innerHTML = `
            <div class="fleet-header">
                <span class="fleet-plat">${car.plat}</span>
                <span class="fleet-status"><i class="dot ${STATUS_DOT[car.status] || ''}"></i>${STATUS_LABEL[car.status] || car.status}</span>
            </div>
            <div class="fleet-merk">${car.merk}</div>
            <div class="fleet-sub">${labelKategori(car.kategori)} · ${car.slot}${car.isBekas ? ' · Bekas' : ''}</div>

            <div class="fleet-condition">
                <div class="fleet-condition-top">
                    <span>Kondisi mesin</span>
                    <strong>${kondisi.toFixed(1).replace('.', ',')}%</strong>
                </div>
                <div class="meter-bar-container">
                    <div class="meter-bar-fill ${meterClass}" style="width:${kondisi}%"></div>
                </div>
            </div>

            <dl class="spec-list">
                <div><dt>Tarif</dt><dd>${formatRupiah(car.tarifHarian)}/hari</dd></div>
                <div><dt>Odometer</dt><dd>${Number(car.odoMeter || 0).toLocaleString('id-ID')} km</dd></div>
                <div><dt>GPS</dt><dd>${hasGps ? 'Terpasang' : 'Belum ada'}</dd></div>
                <div><dt>Penyewa</dt><dd>${car.status === 'DISEWA' && car.penyewa && car.penyewa !== '-' ? car.penyewa : '-'}</dd></div>
            </dl>
            ${gpsTelemetryHtml}

            <div class="fleet-actions">
                ${!hasGps
                    ? `<button class="btn-action btn-mitigate" onclick="actionPasangGPS('${car.plat}')" title="Rp 1.500.000">${icon('locate')}Pasang GPS</button>`
                    : ''
                }
                <button class="btn-action btn-mitigate" onclick="actionServis('${car.plat}')">${icon('wrench')}Servis</button>
                ${canSellUnit ? `<button class="btn-action btn-reject" onclick="actionJualUnit('${car.plat}')" title="Estimasi jual ${formatRupiah(estimasiJual)}">${icon('tag')}Jual</button>` : ''}
            </div>
        `;
        container.appendChild(card);
    });
}

function actionJualUnit(plat) {
    if (!gameState || !gameState.armada) return;
    const car = gameState.armada.find(c => c.plat === plat);
    if (!car) return;
    const estimasiJual = Math.round((car.hargaBeli || 0) * ((car.kondisiMesin || 0) / 100) * 0.70);
    showConfirmModal(
        'Jual Unit Armada',
        `Jual unit ${car.merk} [${car.plat}] (Kondisi ${Math.round(car.kondisiMesin)}%) dengan estimasi harga jual ${formatRupiah(estimasiJual)}?`,
        () => {
            if (window.javaBridge && typeof window.javaBridge.jualMobil === 'function') {
                window.javaBridge.jualMobil(car.plat);
            }
        }
    );
}

function actionPasangGPS(plat) {
    showConfirmModal(
        'Pasang Modul GPS Pro',
        `Pasang modul GPS Tracker & Remote Cutoff pada unit [${plat}] seharga Rp 1.500.000?`,
        () => {
            if (window.javaBridge) window.javaBridge.pasangGPS(plat);
        }
    );
}

function actionServis(plat) {
    showConfirmModal(
        'Servis Berkala Unit',
        `Lakukan servis berkala & ganti oli pada unit [${plat}]?`,
        () => {
            if (window.javaBridge) window.javaBridge.servisMobil(plat);
        }
    );
}

// Render Tab 4: Usaha Facilities (Taploka Business Upgrades)
function renderUsahaFacilities(data) {
    if (!data) return;

    const setOwned = (btnId, owned, ownedText, buyText) => {
        const btn = document.getElementById(btnId);
        if (!btn) return;
        const card = btn.closest('.upgrade-card');
        if (owned) {
            btn.innerHTML = `${icon('check')}${ownedText}`;
            btn.disabled = true;
            btn.classList.add('is-owned');
        } else {
            btn.textContent = buyText;
            btn.disabled = false;
            btn.classList.remove('is-owned');
        }
        if (card) card.classList.toggle('is-owned', owned);
    };

    setOwned('btn-upgrade-cv', Boolean(data.cv), 'CV terdaftar', 'Daftarkan CV');
    setOwned('btn-upgrade-asos', Boolean(data.asos), 'Sudah anggota', 'Gabung asosiasi');
    setOwned('btn-upgrade-mech', Boolean(data.mech), 'Bengkel aktif', 'Buka bengkel');
    setOwned('btn-upgrade-wash', Boolean(data.wash), 'Car wash aktif', 'Pasang car wash');

    // Iklan digital: 3 levels
    const biayaIklan = [0, 3000000, 10000000, 35000000];
    const lvl = data.iklan || 0;
    const descIklan = document.getElementById('desc-iklan');
    const priceIklan = document.getElementById('price-iklan');
    if (lvl >= 3) {
        setOwned('btn-upgrade-iklan', true, 'Level maksimal', '');
        if (descIklan) descIklan.textContent = 'Kampanye penuh, pesanan masuk 1,65× lebih sering';
        if (priceIklan) priceIklan.innerHTML = `<strong>Level 3</strong>dari 3`;
    } else {
        const nextLvl = lvl + 1;
        setOwned('btn-upgrade-iklan', false, '', lvl === 0 ? 'Pasang iklan' : `Naik ke level ${nextLvl}`);
        if (descIklan) descIklan.textContent = `Level sekarang ${lvl} dari 3. Tiap level menambah pesanan masuk`;
        if (priceIklan) priceIklan.innerHTML = `<strong>${formatRupiah(biayaIklan[nextLvl])}</strong>level ${nextLvl}`;
    }
}

function actionUpgradeCV() {
    showConfirmModal(
        'Daftarkan Badan Hukum CV',
        'Daftarkan Badan Hukum CV Rental Resmi seharga Rp 15.000.000?',
        () => {
            if (window.javaBridge && typeof window.javaBridge.upgradeCV === 'function') {
                window.javaBridge.upgradeCV();
            }
        }
    );
}

function actionUpgradeAsosiasi() {
    showConfirmModal(
        'Gabung Asosiasi Rental',
        'Gabung Asosiasi Rental Indonesia seharga Rp 5.000.000 untuk verifikasi blacklist pelanggan?',
        () => {
            if (window.javaBridge && typeof window.javaBridge.upgradeAsosiasi === 'function') {
                window.javaBridge.upgradeAsosiasi();
            }
        }
    );
}

function actionUpgradeBengkel() {
    showConfirmModal(
        'Buka Bengkel In-House',
        'Bangun bengkel & sediakan mekanik in-house seharga Rp 8.000.000 (Dapatkan diskon biaya servis 50%)?',
        () => {
            if (window.javaBridge && typeof window.javaBridge.upgradeBengkel === 'function') {
                window.javaBridge.upgradeBengkel();
            }
        }
    );
}

function actionUpgradeCarWash() {
    showConfirmModal(
        'Pasang Car Wash In-House',
        'Bangun fasilitas cuci mobil & detailing in-house seharga Rp 6.000.000 (Turnaround mobil instan tanpa antri cuci luar)?',
        () => {
            if (window.javaBridge && typeof window.javaBridge.upgradeCarWash === 'function') {
                window.javaBridge.upgradeCarWash();
            }
        }
    );
}

function actionUpgradeIklan() {
    showConfirmModal(
        'Upgrade Iklan Digital',
        'Tingkatkan level kampanye iklan digital Anda?',
        () => {
            if (window.javaBridge && typeof window.javaBridge.upgradeIklan === 'function') {
                window.javaBridge.upgradeIklan();
            }
        }
    );
}

// Render Tab 4: Ringkasan Bisnis & Laporan Laba Rugi (P&L)
function renderStatistikUsaha(stat) {
    const s = stat || {};
    const pemasukan = Number(s.pemasukan) || 0;
    const pengeluaran = Number(s.pengeluaran) || 0;
    const labaBersih = (s.labaBersih !== undefined && s.labaBersih !== null)
        ? Number(s.labaBersih)
        : (pemasukan - pengeluaran);
    const sewaSelesai = Number(s.sewaSelesai) || 0;
    const krisis = Number(s.krisis) || 0;

    const elMasuk = document.getElementById('usaha-kpi-pemasukan');
    const elKeluar = document.getElementById('usaha-kpi-pengeluaran');
    const elLaba = document.getElementById('usaha-kpi-laba');
    const elOps = document.getElementById('usaha-kpi-operasional');
    const elKrisis = document.getElementById('usaha-kpi-krisis');

    if (elMasuk) elMasuk.textContent = formatRupiah(pemasukan);
    if (elKeluar) elKeluar.textContent = formatRupiah(pengeluaran);
    if (elLaba) {
        elLaba.textContent = (labaBersih < 0 ? '−' : '') + formatRupiah(Math.abs(labaBersih));
        elLaba.classList.toggle('pos', labaBersih >= 0);
        elLaba.classList.toggle('neg', labaBersih < 0);
    }
    if (elOps) elOps.innerHTML = `${sewaSelesai}<span class="unit">sewa</span>`;
    if (elKrisis) elKrisis.textContent = `${krisis} kasus krisis`;
}

// Render Tab 4: Ledger
function renderTransactions(transaksi) {
    const container = document.getElementById('transaksi-list-container');
    const countEl = document.getElementById('transaksi-count');
    if (!container) return;
    if (countEl) countEl.textContent = `${transaksi.length} transaksi`;

    if (transaksi.length === 0) {
        container.innerHTML = '<div class="empty-inline">Belum ada transaksi tercatat</div>';
        return;
    }

    // Java already sends the newest entry first
    const rows = transaksi.map(t => {
        const isMasuk = (t.tipe === 'PEMASUKAN');
        return `
            <div class="ledger-row">
                <span class="ledger-type"><i class="dot ${isMasuk ? 'ok' : 'danger'}"></i>${isMasuk ? 'Pemasukan' : 'Pengeluaran'}</span>
                <span class="ledger-desc" title="${t.keterangan}">${t.keterangan}</span>
                <span class="ledger-amt ${isMasuk ? 'pos' : ''}">${isMasuk ? '+' : '−'}${formatRupiah(t.jumlah)}</span>
            </div>
        `;
    });
    container.innerHTML = rows.join('');
}

// Emergency Crisis Management & Branching Engine (Sub-Agent 1)
function checkEmergencyCrisis(krisis) {
    const modal = document.getElementById('modal-krisis');
    if (krisis && krisis.butuhTindakan) {
        const crisisKey = krisis.plat + '|' + krisis.penyewa;
        activeCrisisPlat = krisis.plat;
        document.getElementById('krisis-desc-text').textContent = krisis.pesan;

        // Hanya reset tampilan modal krisis ke AWAL jika krisis baru berbeda dari activeCrisisKey
        if (crisisKey !== activeCrisisKey) {
            activeCrisisKey = crisisKey;
            const statusCard = document.getElementById('krisis-status-card');
            const primaryAction = document.getElementById('krisis-primary-action');
            const escalationList = document.getElementById('krisis-escalation-list');
            const closeBtn = document.getElementById('krisis-close-btn-container');

            if (statusCard) { statusCard.style.display = 'none'; statusCard.className = 'crisis-status'; }
            if (primaryAction) primaryAction.style.display = 'block';
            if (escalationList) escalationList.style.display = 'none';
            if (closeBtn) closeBtn.style.display = 'none';
        }

        modal.style.display = 'flex';
    } else {
        activeCrisisKey = null;
        activeCrisisPlat = null;
        const closeBtn = document.getElementById('krisis-close-btn-container');
        // Jika tombol selesai sedang tampil (menunggu user klik Selesai), biarkan modal terbuka
        if (!closeBtn || closeBtn.style.display !== 'block') {
            modal.style.display = 'none';
        }
    }
}

// Callback dari Java ketika tombol Telepon selesai dievaluasi
function onTeleponResult(message, isSuccess) {
    const statusCard = document.getElementById('krisis-status-card');
    const primaryAction = document.getElementById('krisis-primary-action');
    const escalationList = document.getElementById('krisis-escalation-list');
    const closeBtn = document.getElementById('krisis-close-btn-container');

    if (!statusCard) return;

    statusCard.style.display = 'block';
    statusCard.textContent = message;

    if (isSuccess) {
        // SCENARIO A: Terhubung & Kooperatif (Grace Period + Denda)
        statusCard.className = 'crisis-status is-ok';
        if (primaryAction) primaryAction.style.display = 'none';
        if (escalationList) escalationList.style.display = 'none';
        if (closeBtn) closeBtn.style.display = 'block';
    } else {
        // SCENARIO B: Nomor Mati / Tidak Aktif -> Buka Opsi Eskalasi Lanjutan
        statusCard.className = 'crisis-status is-bad';
        if (primaryAction) primaryAction.style.display = 'none';
        if (escalationList) escalationList.style.display = 'flex';
        if (closeBtn) closeBtn.style.display = 'none';
    }
}

// Callback dari Java ketika tindakan eskalasi selesai
function onEscalationResult(message, isSuccess) {
    const statusCard = document.getElementById('krisis-status-card');
    const escalationList = document.getElementById('krisis-escalation-list');
    const closeBtn = document.getElementById('krisis-close-btn-container');

    if (!statusCard) return;

    statusCard.style.display = 'block';
    statusCard.textContent = message;

    if (isSuccess) {
        statusCard.className = 'crisis-status is-ok';
        if (escalationList) escalationList.style.display = 'none';
        if (closeBtn) closeBtn.style.display = 'block';
    } else {
        statusCard.className = 'crisis-status is-warn';
    }
}

function closeCrisisModal() {
    const modal = document.getElementById('modal-krisis');
    const closeBtn = document.getElementById('krisis-close-btn-container');
    if (closeBtn) closeBtn.style.display = 'none';
    if (modal) modal.style.display = 'none';
    activeCrisisPlat = null;
    activeCrisisKey = null;
}

function resolveCrisis(actionType) {
    if (!activeCrisisPlat) return;
    const plat = activeCrisisPlat;

    if (actionType === 'telepon') {
        if (window.javaBridge) window.javaBridge.aksiTelepon(plat);
    } else if (actionType === 'cutoff') {
        if (window.javaBridge) window.javaBridge.aksiMatikanMesin(plat);
    } else if (actionType === 'polisi') {
        showConfirmModal(
            'Lapor Polisi & Buat BAP',
            'Buat laporan polisi & bayar biaya operasional Rp 5.000.000?',
            () => {
                if (window.javaBridge) window.javaBridge.aksiLaporPolisi(plat);
            }
        );
    } else if (actionType === 'akamsi') {
        showConfirmModal(
            'Mediasi Akamsi / Ormas',
            'Kirim tim ormas / akamsi untuk mediasi lapangan dan negosiasi tebusan?',
            () => {
                if (window.javaBridge) window.javaBridge.aksiByOne(plat);
            }
        );
    } else if (actionType === 'ikhlas') {
        showConfirmModal(
            'Ikhlas Total (Write-Off Aset)',
            `Yakin ingin mengikhlaskan unit [${plat}] dan menghapusnya dari pembukuan aset total loss?`,
            () => {
                if (window.javaBridge) window.javaBridge.aksiIkhlas(plat);
            }
        );
    }
}

// Upgrades
function actionPerluasGarasi() {
    showConfirmModal(
        'Perluas Kapasitas Garasi',
        'Perluas kapasitas garasi (+4 Bay Slot) seharga Rp 15.000.000?',
        () => {
            if (window.javaBridge) window.javaBridge.perluasGarasi();
        }
    );
}

function actionRekrutSupir() {
    showConfirmModal(
        'Rekrut Supir Tetap',
        'Rekrut supir tetap baru seharga Rp 1.000.000 (biaya administrasi & seragam)?',
        () => {
            if (window.javaBridge) window.javaBridge.rekrutSupir();
        }
    );
}

function actionSimpanGame() {
    if (window.javaBridge) window.javaBridge.simpanKeFile();
}

function actionMuatGame() {
    showConfirmModal(
        'Muat Ulang Savegame',
        'Muat ulang state permainan dari file data/gamestate.txt?',
        () => {
            if (window.javaBridge) window.javaBridge.muatDariFile();
        }
    );
}

// Modal Beli Mobil
function openBeliModal() {
    const platInput = document.getElementById('beli-plat');
    if (platInput) platInput.value = '';
    updateBeliPreset();
    document.getElementById('modal-beli').style.display = 'flex';
}

function closeBeliModal() {
    document.getElementById('modal-beli').style.display = 'none';
}

function updateBeliPreset() {
    const kat = document.getElementById('beli-kategori').value;
    const merkInput = document.getElementById('beli-merk');
    const isBekas = document.querySelector('input[name="beli-tipe"]:checked')?.value === 'bekas';

    let baseMerk = 'Toyota All New Avanza';
    let harga = 265000000;
    let tarif = 550000;

    if (kat === 'LCGC') {
        baseMerk = 'Daihatsu Sigra 1.2 R';
        harga = 145000000;
        tarif = 350000;
    } else if (kat === 'MEDIUM_SUV') {
        baseMerk = 'Toyota Innova Reborn Diesel';
        harga = 460000000;
        tarif = 900000;
    } else if (kat === 'MEWAH_VIP') {
        baseMerk = 'Toyota Alphard VIP Luxury';
        harga = 1400000000;
        tarif = 2800000;
    }

    merkInput.value = baseMerk;

    // Reflect the chosen option on its card (no :has() in JavaFX WebKit)
    document.querySelectorAll('#beli-tipe-row .choice-card').forEach(card => {
        const input = card.querySelector('input');
        card.classList.toggle('is-checked', Boolean(input && input.checked));
    });

    const preview = document.getElementById('beli-price-preview');
    if (preview) {
        if (isBekas) {
            preview.innerHTML = `<span>Harga bekas, diskon 40% dari ${formatRupiah(harga)}</span><strong>${formatRupiah(harga * 0.60)}</strong>`;
        } else {
            preview.innerHTML = `<span>Harga unit baru</span><strong>${formatRupiah(harga)}</strong>`;
        }
    }
}

function submitBeliMobil() {
    const kat = document.getElementById('beli-kategori').value;
    const plat = document.getElementById('beli-plat').value.trim();
    const merk = document.getElementById('beli-merk').value.trim();
    const isBekas = document.querySelector('input[name="beli-tipe"]:checked')?.value === 'bekas';

    if (!plat || !merk) {
        showToastAlert('Isi plat nomor dan merk kendaraan', false);
        return;
    }

    let harga = 265000000;
    let tarif = 550000;
    if (kat === 'LCGC') { harga = 145000000; tarif = 350000; }
    else if (kat === 'MEDIUM_SUV') { harga = 460000000; tarif = 900000; }
    else if (kat === 'MEWAH_VIP') { harga = 1400000000; tarif = 2800000; }

    if (window.javaBridge) {
        if (isBekas && typeof window.javaBridge.beliMobilBekas === 'function') {
            window.javaBridge.beliMobilBekas(kat, plat, merk, harga, tarif);
        } else {
            window.javaBridge.beliMobil(kat, plat, merk, harga, tarif);
        }
        closeBeliModal();
    }
}

