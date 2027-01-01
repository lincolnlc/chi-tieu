"""Chạy app thật trên máy ảo Android: gửi thông báo mẫu, bấm giao diện, đối chiếu cơ sở dữ liệu."""
import datetime, os, re, shlex, subprocess, sys, time
import xml.etree.ElementTree as ET

APP = "com.lincoln.chitieu"
DB = f"/data/data/{APP}/databases/chitieu.db"
os.makedirs("anh", exist_ok=True)
sai = []


def adb(*a, kt=True, t=90):
    r = subprocess.run(["adb", *a], capture_output=True, text=True, timeout=t)
    if kt and r.returncode:
        print("adb", a, r.stdout, r.stderr)
    return r.stdout.strip()


def sh(s, **k):
    return adb("shell", s, **k)


def sql(q):
    return sh(f"sqlite3 {DB} {shlex.quote(q)}")


def dung(ten, mong, ra):
    ok = str(mong) == str(ra)
    print("OK  " if ok else "SAI ", ten, "" if ok else f": mong {mong!r}, ra {ra!r}", flush=True)
    if not ok:
        sai.append(ten)


def cho(f, mong=None, t=25):
    het = time.time() + t
    v = None
    while time.time() < het:
        v = f()
        if (v == mong) if mong is not None else v:
            return v
        time.sleep(1)
    return v


def anh(ten):
    with open(f"anh/{ten}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)


def nut():
    for _ in range(4):
        sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", kt=False)
        x = subprocess.run(["adb", "exec-out", "cat", "/sdcard/u.xml"], capture_output=True).stdout.decode("utf8", "replace")
        try:
            return list(ET.fromstring(x).iter("node"))
        except ET.ParseError:
            time.sleep(1)
    return []


THANH = ("Tổng quan", "Lịch sử", "Ghi tay", "Cài đặt")


def tim(chu, khop=False):
    ds = nut()
    # Nút nằm sau thanh dưới của app thì chưa bấm được, phải cuộn thêm
    day = min((int(re.findall(r"\d+", n.get("bounds"))[1]) for n in ds if n.get("text") == "Tổng quan" and int(re.findall(r"\d+", n.get("bounds"))[1]) > 1500), default=99999)
    for n in ds:
        for s in (n.get("text") or "", n.get("content-desc") or ""):
            if (s.strip() == chu) if khop else (chu.lower() in s.lower()):
                b = list(map(int, re.findall(r"\d+", n.get("bounds"))))
                if b[2] > b[0] and b[3] > b[1] and (chu in THANH or (b[1] + b[3]) // 2 < day - 20):
                    return n, b
    return None


def bam(chu, khop=True, t=20, cuon=0):
    for _ in range(cuon + 1):
        r = cho(lambda: tim(chu, khop), t=t if not cuon else 4)
        if r:
            b = r[1]
            sh(f"input tap {(b[0] + b[2]) // 2} {(b[1] + b[3]) // 2}")
            time.sleep(1.5)
            return True
        sh("input swipe 500 1500 500 800 500")
        time.sleep(1)
    print("không thấy nút:", chu, "| đang có:", [n.get("text") for n in nut() if n.get("text")][:40])
    return False


def chon_tep(ten):
    r = cho(lambda: tim(ten))
    if not r:
        return print("không thấy tệp", ten)
    b = r[1]
    x, y = (b[0] + b[2]) // 2, (b[1] + b[3]) // 2
    cach = [f"input swipe {x} {y} {x} {y} 90", f"input swipe {x} {y - 350} {x} {y - 350} 90", f"input touchscreen tap {x} {y}",
            "input keyevent TAB ENTER", "input keyevent DPAD_DOWN ENTER", "input keyevent DPAD_DOWN DPAD_DOWN ENTER"]
    for c in cach:
        sh(c); time.sleep(3)
        o = sh("dumpsys activity activities | grep -m1 topResumedActivity")
        print("   chọn tệp:", c, "->", o.strip()[:110], flush=True)
        if APP in o:
            return
    anh("loi_" + ten); sh("input keyevent BACK")


so = 100


def gui(goi, nd, td="Thông báo", id=None):
    global so
    so += 1
    sh(f"am broadcast -f 0x20 -n {goi}/com.lincoln.gialap.Gui --ei id {id or so} --es td {shlex.quote(td)} --es nd {shlex.quote(nd)}")
    time.sleep(2)


VCB, VIETIN, MOMO = "com.VCB", "com.vietinbank.ipay", "com.mservice.momotransfer"
nay = datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=7)))


def vcb(tien, nd, lech=0):
    return f"Số dư TK VCB 0123456789 {tien} VND lúc {(nay + datetime.timedelta(seconds=lech)):%d-%m-%Y %H:%M:%S}. Số dư 1,234,567 VND. Ref {nd}"


def vietin(tien, nd):
    return f"TK 12xxx345|GD: {tien}VND {nay:%d/%m/%y %H:%M} |SD: 777VND|DEN: NGUYEN A - 111122223333|ND: {nd}"


def chi():
    return sql("select coalesce(sum(so_tien),0) from giao_dich where loai='CHI'")


# ---------- chuẩn bị ----------
adb("root"); time.sleep(3); adb("wait-for-device")
sh("settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put global animator_duration_scale 0")
for g in (VCB, VIETIN, MOMO):
    print(adb("install", "-r", f"gia/{g}.apk")); sh(f"pm grant {g} android.permission.POST_NOTIFICATIONS")
print(adb("install", "-r", "app/build/outputs/apk/debug/app-debug.apk"))
sh(f"pm grant {APP} android.permission.POST_NOTIFICATIONS")
adb("logcat", "-c")
sh(f"am start -W -n {APP}/.MainActivity")
sh(f"cmd jobscheduler run -f {APP} 7"); time.sleep(3)
dung("vừa cài chưa báo động sai", "0", str(sh("dumpsys notification --noredact").count("App không còn đọc được thông báo")))
dung("mở app, chưa có quyền", True, bool(cho(lambda: tim("App chưa đọc được thông báo"), t=60)))
anh("1_chua_quyen")
bam("Mở quyền"); time.sleep(2); anh("2_trang_quyen")
dung("nút Mở quyền tới đúng trang hệ thống", True, "settings" in sh("dumpsys activity activities | grep -m1 -i topResumedActivity").lower())
sh("input keyevent BACK")
sh(f"cmd notification allow_listener {APP}/{APP}.DocThongBaoService"); time.sleep(4)
sh(f"am start -W -n {APP}/.MainActivity"); time.sleep(2)

# ---------- thử đường ống ----------
bam("Cài đặt")
bam("Thử đọc một thông báo giả", cuon=8)
dung("thử đọc thông báo giả", "OK", cho(lambda: sql("select substr(gia_tri,1,2) from cau_hinh where ten='ket_qua_thu'"), "OK"))
anh("3_thu_doc")
bam("Tổng quan")

gui(VCB, vcb("-50,000", "MBVCB.1234567890.cafe"))
dung("VCB ghi đúng", "VCB|CHI|50000|an|XONG", cho(lambda: sql("select nguon,loai,so_tien,nhom,trang_thai from giao_dich order by id desc limit 1")))
dung("không lưu số dư, số tài khoản", "0", sql("select count(*) from giao_dich where noi_dung like '%1,234,567%' or noi_dung like '%0123456789%' or noi_dung like '%1234567890%'"))
gui(VCB, vcb("-50,000", "MBVCB.1234567890.cafe"))
dung("gửi lại không đếm trùng", "50000", chi())
gui(VIETIN, vietin("-70,000", "mua do"))
dung("VietinBank chờ phân nhóm", "VIETIN|CHI|70000||CHO|CHUA_NHOM", sql("select nguon,loai,so_tien,nhom,trang_thai,ly_do from giao_dich order by id desc limit 1"))
sh("cmd statusbar expand-notifications"); time.sleep(2)
dung("thông báo hỏi nhóm hiện ra", True, bool(tim("70.000đ là khoản gì?")))
anh("5_thanh_thong_bao")
for _ in range(3):
    if tim("Mua sắm", True):
        break
    r = tim("70.000đ là khoản gì?")
    if not r:
        break
    giua = (r[1][1] + r[1][3]) // 2
    mui = [list(map(int, re.findall(r"\d+", n.get("bounds")))) for n in nut() if "xpand" in (n.get("content-desc") or "")]
    mui = sorted(mui, key=lambda v: abs((v[1] + v[3]) // 2 - giua))
    if mui:
        sh(f"input tap {(mui[0][0] + mui[0][2]) // 2} {(mui[0][1] + mui[0][3]) // 2}")
    time.sleep(2)
anh("5b_mo_rong")
bam("Mua sắm")
dung("chạm nhóm trên thông báo", "XONG|mua", cho(lambda: sql("select trang_thai,nhom from giao_dich where so_tien=70000"), "XONG|mua"))
sh("cmd statusbar collapse"); time.sleep(1)
gui(VCB, vcb("-150,000", "MOMO", 5)); gui(MOMO, "Thanh toán thành công 150.000đ cho Highlands", "MoMo")
dung("MoMo qua ngân hàng đếm một lần", "270000", chi())
gui(VCB, "Ma OTP cua quy khach la 987654")
dung("OTP không lưu", "0", sql("select (select count(*) from nhat_ky where noi_dung like '%987654%')+(select count(*) from giao_dich where noi_dung like '%987654%')"))
gui(MOMO, "Thanh toán Grab 90.000đ thất bại", "MoMo")
dung("giao dịch thất bại không tính", "270000", chi())
anh("4_tong_quan")

# ---------- xử lý trong app ----------
sh(f"am start -W -n {APP}/.MainActivity"); time.sleep(2)
gui(VCB, vcb("-500,000", "chuyen tien", 20)); gui(VIETIN, vietin("+500,000", "chuyen tien"))
dung("gợi ý nội bộ", "2", sql("select count(*) from giao_dich where ly_do='NOI_BO'"))
anh("6_noi_bo")
bam("Đúng, không tính chi", cuon=4)
dung("xác nhận nội bộ trong app", "270000|2", chi() + "|" + sql("select count(*) from giao_dich where loai='CHUYEN' and so_tien=500000"))

# ghi tay
bam("Ghi tay"); time.sleep(1)
r = cho(lambda: next((n for n in nut() if n.get("class", "").endswith("EditText")), None))
if r is not None:
    b = list(map(int, re.findall(r"\d+", r.get("bounds")))); sh(f"input tap {(b[0] + b[2]) // 2} {(b[1] + b[3]) // 2}"); time.sleep(1); sh("input text 35000"); time.sleep(1)
anh("7_ghi_tay")
bam("Ăn uống", cuon=2); bam("Ghi", cuon=5)
dung("ghi tay", "TIEN_MAT|35000|an", cho(lambda: sql("select nguon,so_tien,nhom from giao_dich where nguon='TIEN_MAT'")))

# ---------- tắt bật lại ----------
truoc = sql("select count(*) from giao_dich")
sh(f"kill -9 $(pidof {APP})", kt=False); time.sleep(8)
gui(VCB, vcb("-11,000", "MBVCB.1234567899.cafe", 40))
dung("bị tắt ngang vẫn đọc tiếp, không ghi lặp", str(int(truoc) + 1), cho(lambda: sql("select count(*) from giao_dich"), str(int(truoc) + 1)))

# ---------- sao lưu, khôi phục ----------
sh(f"am start -W -n {APP}/.MainActivity"); time.sleep(3)
bam("Cài đặt"); bam("Sao lưu", cuon=12); time.sleep(3); anh("8_sao_luu")
bam("SAVE") or bam("Save") or bam("Lưu")
dung("đã sao lưu", "1", cho(lambda: sql("select count(*) from cau_hinh where ten='sao_luu_cuoi'"), "1"))
luc = sql("select count(*),sum(so_tien) from giao_dich")
sql("delete from giao_dich where nguon='VCB'")
bam("Khôi phục", cuon=4); bam("Chọn tệp và thay dữ liệu"); time.sleep(3); anh("9_chon_tep")
chon_tep("chi-tieu-sao-luu")
dung("khôi phục đủ dữ liệu", luc, cho(lambda: sql("select count(*),sum(so_tien) from giao_dich"), luc))
time.sleep(3)
dung("khôi phục xong không ghi lặp", luc, sql("select count(*),sum(so_tien) from giao_dich"))
open("rac.json", "w").write('{"app":"ChiTieu","phienBan":1,"daXuLy":[],"cauHinh":{"nhom":[null]},"giaoDich":[]}')
adb("push", "rac.json", "/sdcard/Download/rac-hong.json")
sh("content call --uri content://media --method scan_volume --arg external_primary", kt=False); time.sleep(2)
bam("Khôi phục", cuon=4); bam("Chọn tệp và thay dữ liệu"); time.sleep(3)
chon_tep("rac-hong"); time.sleep(3); anh("10_tep_hong")
dung("tệp hỏng không làm mất dữ liệu", luc, sql("select count(*),sum(so_tien) from giao_dich"))

# ---------- giao diện ----------
sh(f"am start -W -n {APP}/.MainActivity"); time.sleep(2)
bam("Tổng quan"); anh("11_tong_quan"); sh("input swipe 500 1700 500 500 300"); time.sleep(1); anh("12_the"); bam("Lịch sử"); anh("13_lich_su")
sh("cmd uimode night yes"); time.sleep(3); sh(f"am start -W -n {APP}/.MainActivity"); time.sleep(3); anh("14_toi")
sh("input keyevent BACK"); time.sleep(2)

sh(f"cmd notification disallow_listener {APP}/{APP}.DocThongBaoService"); time.sleep(3)
sh(f"cmd jobscheduler run -f {APP} 7"); time.sleep(4)
dung("mất quyền thì báo", True, "App không còn đọc được thông báo" in sh("dumpsys notification --noredact"))

lg = adb("logcat", "-d")
open("anh/logcat.txt", "w").write("\n".join(x for x in lg.splitlines() if re.search(r"chitieu|ChiTieu|AndroidRuntime|chromium|JobScheduler.*lincoln", x)))
loi = [x for x in lg.splitlines() if re.search(r"FATAL EXCEPTION|ANR in com\.lincoln|E ChiTieu|chromium.*(Uncaught|Refused to)", x)]
dung("không crash, không lỗi giao diện", [], loi[:10])
dung("lịch kiểm tra hằng ngày đã đặt", True, APP in sh(f"dumpsys jobscheduler | grep -A2 'JOB .*{APP}'"))
print(f"\n{len(sai)} mục sai: {sai}")
sys.exit(1 if sai else 0)
