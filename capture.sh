set -eu
mkdir -p screens
app=dev.routinedonut
adb root || true
adb wait-for-device
sleep 3
adb shell input keyevent 82
adb shell settings put global auto_time 0
adb shell settings put global auto_time_zone 0
adb shell settings put system screen_off_timeout 1800000
adb shell settings put global heads_up_notifications_enabled 0
adb shell wm size 1080x2340
adb shell wm density 420
adb shell settings put system time_12_24 24
adb shell date 121619302026.00 || true
adb shell date
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb shell cmd locale set-app-locales "$app" --user 0 --locales ko-KR || true
adb shell cmd locale get-app-locales "$app" --user 0 || true
python3 - <<'PY' >/tmp/routine.xml
import json,datetime as dt,subprocess
date=dt.date.fromisoformat(subprocess.check_output(['adb','shell','date','+%F']).decode().strip())
data=[]
for i,(title,start,end,color,week) in enumerate([
 ('아침 산책',420,465,2,range(1,8)),('책 읽기',480,540,3,range(1,8)),('집중 작업',570,720,4,range(1,6)),('점심 약속',720,790,1,[]),('프로젝트 작업',840,1020,0,range(1,6)),('저녁 식사',1050,1110,5,[]),('기타 연습',1140,1200,1,[1,3,5]),('하루 돌아보기',1290,1350,2,range(1,8)),('수면',1380,390,0,[])]):
 days=list(week)
 if i==6 and date.isoweekday() not in days:days.append(date.isoweekday())
 first=date.replace(day=1) if days else date
 done=[str(date.replace(day=d)) for d in range(1,date.day+1) if (days or d==date.day) and (not days or date.replace(day=d).isoweekday() in days) and ((d<date.day and (d*3+i*7)%11>2) or (d==date.day and i in [0,1,2,3,5]))]
 data.append(dict(id=str(i),title=title,first=str(first),start=start,end=end,color=color,days=days,completed=done,**{'except':[]}))
print('<map><string name="plans">'+json.dumps(data,ensure_ascii=False)+'</string></map>')
PY
adb shell run-as "$app" mkdir -p shared_prefs
adb shell -T "run-as $app sh -c 'cat >shared_prefs/routine.xml'" </tmp/routine.xml
adb shell am start -W -n "$app/.MainActivity"
sleep 6
snap() {
 sleep 2
 adb exec-out screencap -p > "screens/$1.png"
 adb shell uiautomator dump /sdcard/tree.xml >/dev/null || true
 adb exec-out cat /sdcard/tree.xml > /tmp/tree.xml
 python3 -c "import xml.etree.ElementTree as e;print([(x.get('text'),x.get('bounds')) for x in e.parse('/tmp/tree.xml').iter('node') if x.get('text')][:25])" || true
}
tap() {
 local coords
 coords=$(python3 - "$1" <<'PY'
import xml.etree.ElementTree as e,re,sys
for x in e.parse('/tmp/tree.xml').iter('node'):
 if x.get('text') in sys.argv[1].split('|'):
  a,b,c,d=map(int,re.findall(r'\d+',x.get('bounds')))
  print((a+c)//2,(b+d)//2)
  break
PY
)
 adb shell input tap ${coords:-$2}
}
snap today
tap '아침 산책' '260 1330'
snap editor
adb shell am force-stop "$app"
adb shell am start -W -n "$app/.MainActivity"
sleep 3
tap '기록|History' '540 2150'
snap history
tap '설정|Settings' '880 2150'
snap settings
adb shell am force-stop "$app"
adb shell wm density 240
adb shell wm size 1800x1350
sleep 3
adb shell am start -W -n "$app/.MainActivity"
sleep 4
snap wide
tap '기록|History' '55 215'
snap calendar
