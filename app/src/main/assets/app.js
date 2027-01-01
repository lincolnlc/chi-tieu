'use strict';
/* Giao diện. Nội dung thông báo luôn được chèn dưới dạng chữ thuần, không bao giờ dưới dạng HTML. */

const NGUON = { VCB: 'Vietcombank', VIETIN: 'VietinBank', MOMO: 'MoMo', TIEN_MAT: 'Tiền mặt' };
const MAU_NGUON = { VCB: 'la', VIETIN: 'troi', MOMO: 'hong', TIEN_MAT: 'vang' };
const LOAI = { CHI: 'Chi', THU: 'Thu', CHUYEN: 'Chuyển nội bộ', BO: 'Không tính' };
const MAU = ['la', 'troi', 'hong', 'cam', 'tim', 'vang', 'bien', 'da'];
const LY_DO_LOG = { BI_AN: 'Android ẩn nội dung', CHUA_DOC_DUOC: 'Có số tiền nhưng chưa đọc được', KHONG_PHAI: 'Không phải giao dịch', TRUNG: 'Trùng, đã bỏ', THAT_BAI: 'Giao dịch thất bại hoặc chưa xong', CO_OTP: 'Có mã bí mật, không lưu nội dung' };
const GIO_VN = 7 * 3600e3;

let D = null;
const S = { trang: 'tong', thang: null, xem: 'nhom', loc: {}, tim: '' };

/* ---------- tiện ích ---------- */

const $ = id => document.getElementById(id);
function h(the, thuoc, ...con) {
  const e = document.createElement(the);
  for (const [k, v] of Object.entries(thuoc || {})) {
    if (v == null || v === false) continue;
    if (k.startsWith('on')) e.addEventListener(k.slice(2), v);
    else if (k === 'style') for (const [a, b] of Object.entries(v)) e.style.setProperty(a, b);
    else if (k === 'value') e.value = v;
    else e.setAttribute(k, v === true ? '' : v);
  }
  e.append(...con.flat(9).filter(x => x != null && x !== false));
  return e;
}
const dem = n => Math.round(n).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
const tien = n => (n < 0 ? '-' : '') + dem(Math.abs(n)) + 'đ';
const gon = n => n >= 1e6 ? (n / 1e6).toFixed(n >= 1e7 ? 0 : 1).replace('.', ',').replace(',0', '') + ' triệu' : tien(n);
const soTu = s => Number(String(s).replace(/\D/g, '')) || 0;
const iso = ms => new Date(ms + GIO_VN).toISOString();          // giờ Việt Nam, không phụ thuộc máy
const ngayCua = ms => iso(ms).slice(0, 10);
const thangCua = ms => iso(ms).slice(0, 7);
const tuIso = s => Date.parse(s + (s.length === 16 ? ':00' : '') + '+07:00');
const khongDau = s => s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd');
const homNay = () => ngayCua(Date.now());
const tenThang = t => 'Tháng ' + Number(t.slice(5)) + ', ' + t.slice(0, 4);
const doiThang = (t, k) => { const d = new Date(Date.UTC(+t.slice(0, 4), +t.slice(5) - 1 + k, 1)); return d.toISOString().slice(0, 7); };
const soNgay = t => new Date(Date.UTC(+t.slice(0, 4), +t.slice(5), 0)).getUTCDate();
const cong = a => a.reduce((s, x) => s + x.soTien, 0);
const nhomCua = id => D.cauHinh.nhom.find(n => n.id === id);
const giuSo = e => { const v = soTu(e.target.value); e.target.value = v ? dem(v) : ''; };

let hen;
function nhan(s) { const e = $('loi-nhan'); e.textContent = s; e.hidden = false; clearTimeout(hen); hen = setTimeout(() => { e.hidden = true; }, 2600); }

/* ---------- tính toán (tách riêng để thử được) ---------- */

function tinhThang(duLieu, thang, nay) {
  const ds = duLieu.giaoDich.filter(g => thangCua(g.thoiGian) === thang);
  const chi = ds.filter(g => g.loai === 'CHI');
  const n = soNgay(thang);
  const theoNgay = Array(n).fill(0);
  chi.forEach(g => { theoNgay[+ngayCua(g.thoiGian).slice(8) - 1] += g.soTien; });
  const kq = {
    ds, chi, theoNgay, daChi: cong(chi),
    choXacNhan: cong(chi.filter(g => g.trangThai === 'CHO')),
    momoTreo: cong(ds.filter(g => g.lyDo === 'MOMO_TREO' && g.trangThai === 'CHO')),
    conHomNay: null
  };
  const { nganSach, coDinh } = duLieu.cauHinh;
  if (nganSach != null && thang === nay.slice(0, 7)) {
    const ngay = +nay.slice(8);
    kq.chuaTra = coDinh.filter(c => c.daTra !== thang).reduce((s, c) => s + c.soTien, 0);
    kq.ngayCon = n - ngay + 1;
    const chiHomNay = theoNgay[ngay - 1];
    const truoc = kq.daChi - chiHomNay;
    kq.conHomNay = Math.round((nganSach - kq.chuaTra - truoc) / kq.ngayCon - chiHomNay);
    kq.conThang = nganSach - kq.chuaTra - kq.daChi;
  }
  return kq;
}

/* ---------- lưu ---------- */

function luu(g, loi) {
  const e = App.luuGiaoDich(JSON.stringify(g));
  if (e) { nhan(e); return false; }
  if (loi) nhan(loi);
  napLai();
  return true;
}
function luuCauHinh(loi) {
  const e = App.luuCauHinh(JSON.stringify(D.cauHinh));
  nhan(e || loi || 'Đã lưu');
  napLai();
}
function napLai() { D = JSON.parse(App.duLieu()); ve(); }
window.taiLai = () => { if ($('tam').hidden && !document.activeElement?.matches('input,select')) napLai(); };
window.quayLai = () => {
  if (!$('tam').hidden) { dongTam(); return true; }
  if (S.trang !== 'tong') { chuyen('tong'); return true; }
  return false;
};

/* ---------- khung ---------- */

function chuyen(t, loc) { S.trang = t; S.loc = loc || {}; S.tim = ''; ve(); $('trang').scrollTop = 0; }
function ve() {
  const t = $('trang'), cuon = t.scrollTop;
  t.replaceChildren(...[{ tong: veTong, su: veSu, cai: veCai }[S.trang]()].flat(9).filter(Boolean));
  t.scrollTop = cuon;
  const nut = (ma, ten) => h('button', { onclick: () => chuyen(ma), 'aria-current': S.trang === ma && 'page' }, ten);
  $('thanh').replaceChildren(nut('tong', 'Tổng quan'), nut('su', 'Lịch sử'),
    h('button', { onclick: () => moSua(null) }, 'Ghi tay'), nut('cai', 'Cài đặt'));
}
function moTam(...con) { $('tam').replaceChildren(...con.flat(9).filter(Boolean)); $('tam').hidden = $('nen-tam').hidden = false; $('trang').inert = $('thanh').inert = true; $('tam').scrollTop = 0; }
function dongTam() { $('tam').hidden = $('nen-tam').hidden = true; $('trang').inert = $('thanh').inert = false; napLai(); }
$('nen-tam').addEventListener('click', dongTam);

/* ---------- tổng quan ---------- */

function veTong() {
  const nay = homNay(), thangNay = nay.slice(0, 7);
  const thang = S.thang || thangNay;
  const k = tinhThang(D, thang, nay);
  const cu = doiThang(thangNay, -12);
  const di = b => { const t = doiThang(thang, b); S.thang = t === thangNay ? null : t; ve(); };

  let dau;
  if (k.conHomNay != null) {
    const qua = k.conHomNay < 0;
    dau = h('div', {}, h('span', { class: 'cau' }, qua ? 'Hôm nay đã tiêu quá' : 'Hôm nay còn được tiêu'),
      h('strong', { class: 'to so' + (qua ? ' qua' : '') }, tien(Math.abs(k.conHomNay))),
      h('p', { class: 'phu' }, k.conThang >= 0
        ? `Tháng này còn ${tien(k.conThang)} cho ${k.ngayCon} ngày` + (k.chuaTra ? `, đã để riêng ${tien(k.chuaTra)} khoản cố định.` : '.')
        : `Đã vượt ngân sách tháng ${tien(-k.conThang)}.`));
  } else {
    dau = h('div', {}, h('span', { class: 'cau' }, 'Đã chi trong tháng'), h('strong', { class: 'to so' }, tien(k.daChi)),
      thang === thangNay && h('button', { class: 'lien', onclick: () => chuyen('cai') }, 'Đặt ngân sách để biết hôm nay còn tiêu được bao nhiêu'));
  }

  const max = Math.max(...k.theoNgay, 1);
  const dai = h('div', { class: 'dai' }, k.theoNgay.map((v, i) => {
    const ng = thang + '-' + String(i + 1).padStart(2, '0');
    return h('button', { class: ng === nay ? 'nay' : ng > nay ? 'sap' : '', disabled: ng > nay, 'aria-label': `Ngày ${i + 1}: ${tien(v)}`,
      onclick: () => chuyen('su', { ngay: ng }) }, h('i', { style: { height: v ? Math.max(6, v / max * 100) + '%' : '3px' } }));
  }));

  const sot = D.nhatKy.filter(x => (x.lyDo === 'BI_AN' || x.lyDo === 'CHUA_DOC_DUOC') && ngayCua(x.luc) >= ngayCua(Date.now() - 7 * 864e5)).length;
  return [
    h('div', { class: 'thang' }, h('button', { class: 'mui', 'aria-label': 'Tháng trước', disabled: thang <= cu, onclick: () => di(-1) }, '‹'),
      h('strong', {}, tenThang(thang)), h('button', { class: 'mui', 'aria-label': 'Tháng sau', disabled: thang >= thangNay, onclick: () => di(1) }, '›')),
    !D.coQuyen && veXinQuyen(),
    D.coQuyen && !D.guiDuoc && h('div', { class: 'bao' }, h('strong', {}, 'Thông báo của app đang tắt'),
      h('p', {}, 'App vẫn ghi sổ nhưng không hỏi nhóm hay cảnh báo được.'), h('div', { class: 'nut-nhom' }, h('button', { class: 'vien', 'data-mau': 'la', onclick: () => App.moBao() }, 'Bật thông báo'))),
    sot > 0 && h('div', { class: 'bao' }, h('strong', {}, `${sot} thông báo có thể chưa được ghi`),
      h('p', {}, 'App nhận được trong 7 ngày qua nhưng không đọc được nội dung.'), h('button', { class: 'lien', onclick: moNhatKy }, 'Xem nhật ký')),
    dau, k.daChi > 0 && dai,
    k.daChi > 0 && h('div', { class: 'moc phu nho' }, h('span', {}, '1'), h('span', {}, `Đã chi ${tien(k.daChi)}` + (k.choXacNhan ? `, gồm ${tien(k.choXacNhan)} chờ xác nhận` : '')), h('span', {}, String(soNgay(thang)))),
    veCanXem(), veThe(k, thang)
  ];
}

function veXinQuyen() {
  return h('div', { class: 'bao' }, h('strong', {}, 'App chưa đọc được thông báo'),
    h('ol', {}, h('li', {}, 'Chạm "Mở quyền", bật Chi Tiêu.'),
      h('li', {}, 'Nếu máy báo "Cài đặt bị hạn chế": chạm "Thông tin app", chọn dấu ba chấm ở góc trên, rồi "Cho phép cài đặt bị hạn chế", và làm lại bước 1.')),
    h('div', { class: 'nut-nhom' }, h('button', { class: 'vien', 'data-mau': 'la', onclick: () => App.moQuyen() }, 'Mở quyền'),
      h('button', { class: 'vien tron', onclick: () => App.moThongTinApp() }, 'Thông tin app')));
}

const nutNhom = (chon, dangChon) => D.cauHinh.nhom.map(n =>
  h('button', { class: 'vien', 'data-mau': n.mau, 'aria-pressed': dangChon === undefined ? null : String(dangChon === n.id), onclick: () => chon(n.id) }, n.ten));

function veCanXem() {
  const ds = D.giaoDich.filter(g => g.trangThai === 'CHO');
  // Hai dòng của một cặp nội bộ chỉ hiện một lần
  const hien = ds.filter(g => !(g.lyDo === 'NOI_BO' && g.ghep && !g.tienRa && ds.some(x => x.id === g.ghep)));
  if (!hien.length) return null;
  const xong = o => ({ trangThai: 'XONG', lyDo: '', ...o });
  const the = g => {
    const luc = iso(g.thoiGian);
    let hoi = '', nut;
    if (g.lyDo === 'NOI_BO') {
      const kia = D.giaoDich.find(x => x.id === g.ghep);
      hoi = `Chuyển giữa ${NGUON[g.nguon]} và ${kia ? NGUON[kia.nguon] : 'tài khoản khác'} của bạn?`;
      const tl = d => { App.noiBo(g.id, d); nhan(d ? 'Đã tính là chuyển nội bộ' : 'Đã giữ là hai khoản riêng'); napLai(); };
      nut = [h('button', { class: 'vien', 'data-mau': 'la', onclick: () => tl(true) }, 'Đúng, không tính chi'), h('button', { class: 'vien tron', onclick: () => tl(false) }, 'Không phải')];
    } else if (g.lyDo === 'MOMO_TREO') {
      hoi = 'Tiền sang MoMo nhưng chưa thấy thông báo MoMo. Khoản này chưa được tính vào chi.';
      nut = [h('button', { class: 'vien', 'data-mau': 'la', onclick: () => luu({ id: g.id, ...xong() }, 'Đã tính là nạp ví') }, 'Chỉ nạp ví'),
        h('button', { class: 'vien tron', onclick: () => moSua({ ...g, loai: 'CHI' }) }, 'Là khoản chi')];
    } else if (g.lyDo === 'NGHI_TRUNG') {
      hoi = 'Có vẻ trùng với một khoản đã ghi. Chưa được tính vào chi.';
      nut = [h('button', { class: 'vien', 'data-mau': 'la', onclick: () => luu({ id: g.id, ...xong() }, 'Đã bỏ khoản trùng') }, 'Bỏ, đã trùng'),
        h('button', { class: 'vien tron', onclick: () => moSua({ ...g, loai: g.tienRa ? 'CHI' : 'THU' }) }, 'Khoản thật')];
    } else {
      nut = nutNhom(id => luu({ id: g.id, nhom: id, ...xong() }, 'Đã xếp vào ' + nhomCua(id).ten), g.nhom || undefined);
      if (g.lyDo === 'NHIEU_SO') {
        hoi = `Thông báo có nhiều số tiền, app chọn ${tien(g.soTien)}. Hãy kiểm tra lại.`;
        nut = [h('button', { class: 'vien', 'data-mau': 'la', onclick: () => moSua(g) }, 'Kiểm tra số tiền')];
      }
      if (g.lyDo === 'MAU_MOMO') hoi = `App đoán là ${nhomCua(g.nhom)?.ten || 'khoản chi'}. Chạm để xác nhận.`;
    }
    return h('article', {}, h('button', { style: { width: '100%' }, onclick: () => moSua(g) },
      h('div', { class: 'hang gian' }, h('span', { class: 'tien so' }, tien(g.soTien)),
        h('span', { class: 'nho' }, `${NGUON[g.nguon]}, ${luc.slice(8, 10)}/${luc.slice(5, 7)} ${luc.slice(11, 16)}`)),
      h('p', { class: 'nho' }, g.noiDung || 'Không có nội dung')), hoi && h('p', {}, hoi), h('div', { class: 'nut-nhom' }, nut));
  };
  return h('section', { class: 'can' }, h('h2', {}, `${hien.length} khoản cần bạn xem`), hien.slice(0, 3).map(the),
    hien.length > 3 && h('button', { class: 'lien', onclick: () => chuyen('su', { cho: true }) }, `Xem cả ${hien.length} khoản`));
}

function veThe(k, thang) {
  const doi = (ma, ten) => h('button', { 'aria-pressed': String(S.xem === ma), onclick: () => { S.xem = ma; ve(); } }, ten);
  const dau = [h('h2', {}, 'Thẻ chi tiêu'), h('div', { class: 'doi' }, doi('nhom', 'Theo nhóm'), doi('nguon', 'Theo nguồn tiền'))];
  if (S.xem === 'nhom') {
    const chuaXep = cong(k.chi.filter(g => !nhomCua(g.nhom)));
    return [dau, h('div', { class: 'luoi' }, D.cauHinh.nhom.map(n => {
      const v = cong(k.chi.filter(g => g.nhom === n.id)), qua = n.tran && v > n.tran;
      return h('button', { class: 'the' + (qua ? ' qua' : ''), 'data-mau': n.mau, style: { '--day': n.tran ? Math.min(100, v / n.tran * 100) + '%' : '0%' },
        onclick: () => chuyen('su', { nhom: n.id, thang }) },
        h('span', { class: 'ten' }, n.ten),
        h('span', {}, h('b', { class: 'so' }, tien(v)), h('span', { class: 'nho' }, n.tran ? (qua ? `Quá ${tien(v - n.tran)}` : `Còn ${tien(n.tran - v)}`) : 'Chưa đặt hạn mức')));
    })), chuaXep > 0 && h('p', { class: 'phu', style: { 'margin-top': '12px' } }, `Còn ${tien(chuaXep)} chưa xếp nhóm.`)];
  }
  return [dau, Object.keys(NGUON).map(n => {
    const a = k.ds.filter(g => g.nguon === n && g.loai !== 'BO'), ra = a.filter(g => g.tienRa), vao = a.filter(g => !g.tienRa);
    const cuoi = D.giaoDich.find(g => g.nguon === n);
    return h('button', { class: 'nguon', onclick: () => chuyen('su', { nguon: n, thang }) },
      h('div', { class: 'hang gian' }, h('strong', {}, h('span', { class: 'tt', 'data-mau': MAU_NGUON[n], style: { background: 'var(--c)' } }), NGUON[n]), h('strong', { class: 'so' }, tien(cong(a.filter(g => g.loai === 'CHI'))))),
      h('p', { class: 'phu nho' }, a.length ? `Tổng tiền ra ${tien(cong(ra))} (${ra.length} lần), tiền vào ${tien(cong(vao))} (${vao.length} lần)` : 'Chưa có giao dịch trong tháng',
        cuoi ? `. Gần nhất ${iso(cuoi.thoiGian).slice(8, 10)}/${iso(cuoi.thoiGian).slice(5, 7)}.` : ''));
  }), h('p', { class: 'phu nho' }, 'So "tổng tiền ra" và số lần với sao kê trong app ngân hàng để biết app có bỏ sót khoản nào không.')];
}

/* ---------- lịch sử ---------- */

function locDs() {
  const l = S.loc, q = khongDau(S.tim), qSo = q.replace(/\D/g, '');
  return D.giaoDich.filter(g => (!l.nhom || (g.nhom === l.nhom && g.loai === 'CHI')) && (!l.nguon || g.nguon === l.nguon) && (!l.cho || g.trangThai === 'CHO') &&
    (!l.ngay || ngayCua(g.thoiGian) === l.ngay) && (!l.thang || thangCua(g.thoiGian) === l.thang) &&
    (!q || khongDau(g.noiDung + ' ' + (nhomCua(g.nhom)?.ten || '') + ' ' + NGUON[g.nguon]).includes(q) || (qSo.length > 2 && String(g.soTien).includes(qSo))));
}
function veDs() {
  const ds = locDs();
  if (!ds.length) return [h('p', { class: 'phu', style: { padding: '32px 0' } }, D.giaoDich.length ? 'Không có giao dịch nào khớp.' : 'Chưa có giao dịch. App sẽ tự ghi khi có thông báo, hoặc bạn chạm "Ghi tay".')];
  const r = [];
  let ng = '';
  for (const g of ds.slice(0, 400)) {
    const n = ngayCua(g.thoiGian);
    if (n !== ng) {
      ng = n;
      const t = cong(ds.filter(x => x.loai === 'CHI' && ngayCua(x.thoiGian) === n));
      const thu = ['Chủ nhật', 'Thứ hai', 'Thứ ba', 'Thứ tư', 'Thứ năm', 'Thứ sáu', 'Thứ bảy'][new Date(n + 'T00:00:00Z').getUTCDay()];
      r.push(h('div', { class: 'ngay' }, h('span', {}, n === homNay() ? 'Hôm nay' : `${thu}, ${n.slice(8)}/${n.slice(5, 7)}`), h('span', { class: 'so phu' }, t ? tien(t) : '')));
    }
    const nhom = nhomCua(g.nhom), chi = g.loai === 'CHI', vao = g.loai === 'THU';
    r.push(h('button', { class: 'dong', onclick: () => moSua(g) },
      h('span', { class: 'cham' + (g.trangThai === 'CHO' ? ' cho' : ''), 'data-mau': chi ? nhom?.mau : null }),
      h('span', { class: 'nd' }, h('span', {}, g.noiDung || nhom?.ten || 'Không có nội dung'),
        h('span', { class: 'phu nho' }, [chi ? nhom?.ten || 'Chưa xếp nhóm' : LOAI[g.loai], NGUON[g.nguon], iso(g.thoiGian).slice(11, 16)].join(', '))),
      h('span', { class: 'tien so' + (vao ? ' thu' : chi ? '' : ' mo') }, (vao ? '+' : '') + tien(g.soTien))));
  }
  return r;
}
function veSu() {
  const hop = h('div', { id: 'ds' }, veDs());
  const l = S.loc, co = Object.keys(l).length;
  const ten = [l.cho && 'Cần xem', l.nhom && nhomCua(l.nhom)?.ten, l.nguon && NGUON[l.nguon], l.ngay && `Ngày ${l.ngay.slice(8)}/${l.ngay.slice(5, 7)}`, l.thang && tenThang(l.thang)].filter(Boolean).join(', ');
  return [h('h1', {}, 'Lịch sử'),
    h('input', { type: 'search', placeholder: 'Tìm nội dung, nhóm hoặc số tiền', 'aria-label': 'Tìm giao dịch', value: S.tim, oninput: e => { S.tim = e.target.value; hop.replaceChildren(...veDs()); } }),
    h('div', { class: 'loc' }, co ? h('button', { class: 'vien tron', onclick: () => chuyen('su') }, `Bỏ lọc: ${ten}`)
      : [h('button', { class: 'vien', onclick: () => chuyen('su', { cho: true }) }, 'Cần xem'),
        Object.entries(NGUON).map(([m, t]) => h('button', { class: 'vien', 'data-mau': MAU_NGUON[m], onclick: () => chuyen('su', { nguon: m }) }, t))]),
    hop];
}

/* ---------- ghi tay, sửa ---------- */

function moSua(g) {
  const moi = !g || !g.id;
  const x = { id: 0, thoiGian: Date.now(), nguon: 'TIEN_MAT', tienRa: true, loai: 'CHI', soTien: 0, noiDung: '', nhom: '', trangThai: 'XONG', lyDo: '', ...g };
  const tienO = h('input', { class: 'lon so', inputmode: 'numeric', placeholder: '0', value: x.soTien ? dem(x.soTien) : '', oninput: giuSo });
  const ndO = h('input', { value: x.noiDung, placeholder: 'Ví dụ: ăn trưa' });
  const gioO = h('input', { type: 'datetime-local', value: iso(x.thoiGian).slice(0, 16) });
  const gioDau = gioO.value;
  const nguonO = h('select', {}, Object.entries(NGUON).map(([m, t]) => h('option', { value: m, selected: m === x.nguon }, t)));
  const nhoO = h('input', { placeholder: 'Ví dụ: highlands' });
  const loaiH = h('div', { class: 'nut-nhom' }), nhomH = h('div', { class: 'nut-nhom' });
  const phanNhom = h('div', { class: 'o' }, h('span', {}, 'Nhóm'), nhomH, !moi && h('label', { style: { 'margin-top': '14px' } },
    h('span', {}, 'Lần sau tự xếp vào nhóm này nếu nội dung có chữ'), nhoO));
  const veNut = () => {
    loaiH.replaceChildren(...Object.entries(LOAI).map(([m, t]) => h('button', { class: 'vien', 'data-mau': 'da', 'aria-pressed': String(x.loai === m), onclick: () => { x.loai = m; veNut(); } }, t)));
    nhomH.replaceChildren(...nutNhom(id => { x.nhom = id; veNut(); }, x.nhom));
    phanNhom.hidden = x.loai !== 'CHI';
  };
  veNut();
  let xoaLan = 0;
  const luuLai = () => {
    const v = soTu(tienO.value);
    if (!v) return nhan('Nhập số tiền trước khi lưu');
    if (x.loai === 'CHI' && !x.nhom) return nhan('Chọn một nhóm trước khi lưu');
    if (!gioO.value) return nhan('Chọn ngày giờ');
    const tu = nhoO.value.trim().toLowerCase();
    const o = { id: x.id, soTien: v, loai: x.loai, nhom: x.loai === 'CHI' ? x.nhom : '', noiDung: ndO.value.trim(), nguon: nguonO.value,
      thoiGian: gioO.value === gioDau ? x.thoiGian : tuIso(gioO.value), trangThai: 'XONG', lyDo: '',
      tienRa: x.loai === 'CHI' ? true : x.loai === 'THU' ? false : x.tienRa };
    if (!luu(o, moi ? 'Đã ghi' : 'Đã lưu')) return;
    if (x.loai === 'CHI' && tu) {
      const n = nhomCua(x.nhom);
      n.tuKhoa = [n.tuKhoa, tu].filter(Boolean).join(', ');
      App.luuCauHinh(JSON.stringify(D.cauHinh));
    }
    dongTam();
  };
  moTam(h('h1', {}, moi ? 'Ghi tay' : 'Sửa giao dịch'),
    h('label', {}, h('span', {}, 'Số tiền (đồng)'), tienO),
    h('div', { class: 'o' }, h('span', {}, 'Loại'), loaiH), phanNhom,
    h('label', {}, h('span', {}, 'Nội dung'), ndO), h('label', {}, h('span', {}, 'Nguồn tiền'), nguonO), h('label', {}, h('span', {}, 'Ngày giờ'), gioO),
    h('button', { class: 'chinh', onclick: luuLai }, moi ? 'Ghi' : 'Lưu'),
    h('div', { class: 'hang gian', style: { 'margin-top': '10px' } }, h('button', { class: 'lien', onclick: dongTam }, 'Đóng'),
      !moi && h('button', { class: 'lien do', onclick: e => { if (!xoaLan++) { e.target.textContent = 'Chạm lần nữa để xóa hẳn'; return; } App.xoa(x.id); nhan('Đã xóa'); dongTam(); } }, 'Xóa')));
}

/* ---------- cài đặt ---------- */

function veCai() {
  const c = D.cauHinh, thang = homNay().slice(0, 7);
  const [kq, kqLuc] = D.ketQuaThu.split('|');
  const thu = { OK: 'Đọc đúng lúc ', BI_AN: 'Android đã ẩn nội dung lúc ', SAI: 'Nhận được nhưng đọc sai lúc ', CHO: 'Chưa nhận được thông báo thử gửi lúc ' }[kq];
  const nganO = h('input', { inputmode: 'numeric', class: 'so', placeholder: 'Ví dụ: 8.000.000', value: c.nganSach ? dem(c.nganSach) : '', oninput: giuSo,
    onchange: e => { c.nganSach = soTu(e.target.value) || null; luuCauHinh('Đã lưu ngân sách'); } });
  return [
    h('h1', {}, 'Cài đặt'),
    !D.coQuyen && veXinQuyen(),
    h('label', {}, h('span', {}, 'Ngân sách mỗi tháng (đồng)'), nganO),

    h('h2', {}, 'Khoản cố định'),
    h('p', { class: 'phu nho' }, 'Tiền nhà, học phí, trả góp... App để riêng số này cho tới khi bạn đánh dấu đã trả.'),
    c.coDinh.map((k, i) => h('div', { class: 'muc hang gian' }, h('button', { onclick: () => moCoDinh(i) }, h('strong', {}, k.ten), h('p', { class: 'phu so' }, tien(k.soTien))),
      h('button', { class: 'vien' + (k.daTra === thang ? '' : ' tron'), 'data-mau': 'la', 'aria-pressed': String(k.daTra === thang),
        onclick: () => { k.daTra = k.daTra === thang ? '' : thang; luuCauHinh(k.daTra ? 'Đã trả tháng này' : 'Chưa trả'); } }, k.daTra === thang ? 'Đã trả' : 'Chưa trả'))),
    h('button', { class: 'lien', onclick: () => moCoDinh(-1) }, 'Thêm khoản cố định'),

    h('h2', {}, 'Nhóm và hạn mức'),
    c.nhom.map((n, i) => h('button', { class: 'dong', 'data-mau': n.mau, onclick: () => moNhom(i) }, h('span', { class: 'cham' }), h('span', { class: 'nd' }, h('span', {}, n.ten), h('span', { class: 'phu nho' }, n.tuKhoa || 'Chưa có từ khóa')), h('span', { class: 'phu so' }, n.tran ? gon(n.tran) : ''))),
    h('button', { class: 'lien', onclick: () => moNhom(-1) }, 'Thêm nhóm'),

    h('h2', {}, 'Đọc thông báo'),
    h('p', {}, h('span', { class: 'tt' + (D.coQuyen && D.dangKetNoi ? '' : ' hong') }), !D.coQuyen ? 'Chưa có quyền' : D.dangKetNoi ? 'Đang hoạt động' : 'Có quyền nhưng chưa kết nối. Hãy tắt rồi bật lại quyền.'),
    thu && h('p', { class: 'phu nho' }, 'Lần thử gần nhất: ' + thu + iso(+kqLuc).slice(11, 19)),
    h('button', { class: 'lien', onclick: () => {
      if (!D.guiDuoc) return nhan('Bật thông báo của app trước khi thử');
      App.thuDoc(); nhan('Đã gửi thông báo thử'); setTimeout(window.taiLai, 2500);
    } }, 'Thử đọc một thông báo giả'),
    h('div', { class: 'muc hang gian' }, h('div', {}, h('strong', {}, 'Tin kết quả đọc MoMo'), h('p', { class: 'phu nho' }, 'Bật khi bạn thấy app đã đọc MoMo đúng nhiều lần.')),
      h('button', { class: 'vien' + (c.tinMomo ? '' : ' tron'), 'data-mau': 'la', 'aria-pressed': String(c.tinMomo), onclick: () => { c.tinMomo = !c.tinMomo; luuCauHinh(c.tinMomo ? 'Đã bật' : 'Đã tắt'); } }, c.tinMomo ? 'Đang bật' : 'Đang tắt')),
    h('label', { class: 'muc' }, h('span', {}, 'Báo khi mấy ngày không có giao dịch (0 là tắt)'),
      h('input', { inputmode: 'numeric', value: c.soNgayBao, onchange: e => { c.soNgayBao = Math.min(60, soTu(e.target.value)); luuCauHinh(); } })),
    h('button', { class: 'lien', onclick: moNhatKy }, `Nhật ký thông báo không ghi sổ (${D.nhatKy.length})`),

    h('h2', {}, 'Dữ liệu'),
    h('p', { class: 'phu nho' }, 'Dữ liệu chỉ nằm trên máy này. Gỡ app hoặc mất máy là mất dữ liệu, nên hãy sao lưu định kỳ. ' +
      (D.saoLuuCuoi ? `Sao lưu gần nhất: ${ngayCua(+D.saoLuuCuoi).split('-').reverse().join('/')}.` : 'Bạn chưa sao lưu lần nào.')),
    h('div', { class: 'nut-nhom' }, h('button', { class: 'vien', 'data-mau': 'la', onclick: () => App.saoLuu() }, 'Sao lưu'),
      h('button', { class: 'vien', 'data-mau': 'troi', onclick: () => App.xuatCsv() }, 'Xuất CSV'),
      h('button', { class: 'vien tron', onclick: moKhoiPhuc }, 'Khôi phục'))
  ];
}

function moKhoiPhuc() {
  moTam(h('h1', {}, 'Khôi phục từ bản sao lưu'), h('p', { style: { 'margin-bottom': '18px' } }, 'Toàn bộ giao dịch và cài đặt hiện có sẽ bị thay bằng dữ liệu trong tệp sao lưu.'),
    h('button', { class: 'chinh', onclick: () => { dongTam(); App.khoiPhuc(); } }, 'Chọn tệp và thay dữ liệu'), h('button', { class: 'lien', onclick: dongTam }, 'Đóng'));
}

function moCoDinh(i) {
  const c = D.cauHinh, k = i < 0 ? { ten: '', soTien: 0, daTra: '' } : c.coDinh[i];
  const t = h('input', { value: k.ten, placeholder: 'Ví dụ: tiền nhà' }), s = h('input', { inputmode: 'numeric', class: 'so', value: k.soTien ? dem(k.soTien) : '', oninput: giuSo });
  moTam(h('h1', {}, i < 0 ? 'Thêm khoản cố định' : 'Sửa khoản cố định'), h('label', {}, h('span', {}, 'Tên'), t), h('label', {}, h('span', {}, 'Số tiền mỗi tháng (đồng)'), s),
    h('button', { class: 'chinh', onclick: () => {
      if (!t.value.trim() || !soTu(s.value)) return nhan('Nhập tên và số tiền');
      Object.assign(k, { ten: t.value.trim(), soTien: soTu(s.value) });
      if (i < 0) c.coDinh.push(k);
      luuCauHinh(); dongTam();
    } }, 'Lưu'),
    h('div', { class: 'hang gian' }, h('button', { class: 'lien', onclick: dongTam }, 'Đóng'), i >= 0 && h('button', { class: 'lien do', onclick: () => { c.coDinh.splice(i, 1); luuCauHinh('Đã xóa'); dongTam(); } }, 'Xóa')));
}

function moNhom(i) {
  const c = D.cauHinh, n = i < 0 ? { id: 'n' + Date.now(), ten: '', mau: MAU[c.nhom.length % 8], tran: null, tuKhoa: '' } : c.nhom[i];
  const dung = D.giaoDich.some(g => g.nhom === n.id);
  const t = h('input', { value: n.ten }), s = h('input', { inputmode: 'numeric', class: 'so', placeholder: 'Để trống nếu không giới hạn', value: n.tran ? dem(n.tran) : '', oninput: giuSo }), k = h('input', { value: n.tuKhoa });
  moTam(h('h1', {}, i < 0 ? 'Thêm nhóm' : 'Sửa nhóm'), h('label', {}, h('span', {}, 'Tên nhóm'), t), h('label', {}, h('span', {}, 'Hạn mức mỗi tháng (đồng)'), s),
    h('label', {}, h('span', {}, 'Từ khóa, cách nhau bằng dấu phẩy'), k),
    h('button', { class: 'chinh', onclick: () => {
      if (!t.value.trim()) return nhan('Nhập tên nhóm');
      Object.assign(n, { ten: t.value.trim(), tran: soTu(s.value) || null, tuKhoa: k.value.trim() });
      if (i < 0) c.nhom.push(n);
      luuCauHinh(); dongTam();
    } }, 'Lưu'),
    h('div', { class: 'hang gian' }, h('button', { class: 'lien', onclick: dongTam }, 'Đóng'),
      i >= 0 && c.nhom.length > 1 && (dung ? h('span', { class: 'phu nho' }, 'Nhóm đang có giao dịch nên không xóa được')
        : h('button', { class: 'lien do', onclick: () => { c.nhom.splice(i, 1); luuCauHinh('Đã xóa'); dongTam(); } }, 'Xóa'))));
}

function moNhatKy() {
  moTam(h('h1', {}, 'Nhật ký'), h('p', { class: 'phu nho' }, 'Thông báo từ VCB, VietinBank, MoMo mà app không ghi sổ. Số dư và số tài khoản đã được bỏ, nhưng tên người có thể vẫn còn: hãy xóa tên trước khi gửi mẫu cho ai.'),
    D.nhatKy.length ? D.nhatKy.map(x => h('div', { class: 'mau' }, h('strong', {}, LY_DO_LOG[x.lyDo] || x.lyDo), h('p', { class: 'phu nho' }, `${NGUON[x.nguon]}, ${iso(x.luc).slice(0, 16).replace('T', ' ')}`), h('p', {}, x.noiDung),
      h('div', { class: 'hang' }, h('button', { class: 'lien', onclick: () => { App.saoChep(x.noiDung); nhan('Đã sao chép'); } }, 'Sao chép mẫu'),
        h('button', { class: 'lien', onclick: () => moSua({ id: 0, nguon: x.nguon, noiDung: x.noiDung.slice(0, 120), thoiGian: x.luc }) }, 'Ghi thành giao dịch')))) : h('p', { style: { padding: '24px 0' } }, 'Chưa có gì.'),
    h('div', { class: 'hang gian' }, h('button', { class: 'lien', onclick: dongTam }, 'Đóng'), D.nhatKy.length > 0 && h('button', { class: 'lien do', onclick: () => { App.xoaNhatKy(); dongTam(); } }, 'Xóa nhật ký')));
}

napLai();
