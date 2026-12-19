#!/usr/bin/env bash
# 生成重度使用的测试素材：多文件夹、多视频、多音频，覆盖多种画面比例与时长。
# 用法：scripts/dev/gen-test-media.sh [输出目录]   （默认系统临时目录下的 oneframe-test-media）
# 依赖 ffmpeg。生成后用 adb push 推到模拟器的 /sdcard/Movies 与 /sdcard/Music，
# 再执行 adb shell content call --uri content://media/ --method scan_volume --arg external_primary
# 让系统媒体库索引新文件，然后在应用的导入页勾选对应文件夹导入。
# 脚本只写输出目录，不触碰项目仓库。体积约 500MB。
set -euo pipefail
OUT="${1:-${TMPDIR:-/tmp}/oneframe-test-media}"
mkdir -p "$OUT/Movies" "$OUT/Music"

SOURCES=(testsrc2 smptebars rgbtestsrc yuvtestsrc pal75bars life cellauto)

vgen() { # 目录 文件名 源 尺寸 时长(秒) 帧率
  local dir="$1" name="$2" src="$3" size="$4" dur="$5" fps="${6:-15}"
  local hue=$((RANDOM % 360))
  mkdir -p "$OUT/Movies/$dir"
  ffmpeg -loglevel error -y \
    -f lavfi -i "${src}=size=${size}:rate=${fps}" \
    -f lavfi -i "sine=frequency=$((180 + RANDOM % 520)):sample_rate=44100" \
    -t "$dur" -vf "hue=h=${hue}" \
    -c:v libx264 -preset ultrafast -crf 36 -pix_fmt yuv420p \
    -c:a aac -b:a 32k -ac 1 -shortest \
    "$OUT/Movies/$dir/$name.mp4"
}

agen() { # 目录 文件名 时长(秒)
  local dir="$1" name="$2" dur="$3"
  mkdir -p "$OUT/Music/$dir"
  ffmpeg -loglevel error -y \
    -f lavfi -i "sine=frequency=$((160 + RANDOM % 700)):sample_rate=44100" \
    -t "$dur" -af "volume=0.5,afade=t=in:d=1,afade=t=out:st=$((dur - 2)):d=2" \
    -c:a aac -b:a 32k -ac 1 \
    "$OUT/Music/$dir/$name.m4a"
}

rand_dur() { echo $(( $1 + RANDOM % ($2 - $1 + 1) )); }
pick_src() { echo "${SOURCES[$((RANDOM % ${#SOURCES[@]}))]}"; }

# 16:9 电影
for i in $(seq -w 1 30); do
  vgen "电影" "电影 $i · $(printf '第%s幕' $((10#$i)))" "$(pick_src)" 480x270 "$(rand_dur 20 120)"
done

# 9:16 竖屏短视频
for i in $(seq -w 1 20); do
  vgen "竖屏短视频" "短视频 $i" "$(pick_src)" 270x480 "$(rand_dur 15 45)"
done

# 1:1 方形
for i in $(seq -w 1 10); do
  vgen "方形素材" "方形 $i" "$(pick_src)" 360x360 "$(rand_dur 10 40)"
done

# 21:9 超宽屏
for i in $(seq -w 1 6); do
  vgen "超宽屏" "超宽屏演示 $i" "$(pick_src)" 630x270 "$(rand_dur 30 80)"
done

# 4:3 老片
for i in $(seq -w 1 8); do
  vgen "老片 4比3" "老片 $i" "$(pick_src)" 480x360 "$(rand_dur 30 100)"
done

# 长视频
vgen "长视频" "长视频 8 分钟" testsrc2 320x180 480 12
vgen "长视频" "长视频 12 分钟" smptebars 320x180 720 12
vgen "长视频" "长视频 20 分钟" rgbtestsrc 320x180 1200 12

# 剧集（嵌套文件夹）
for i in $(seq -w 1 12); do vgen "剧集/第一季" "S01E$i" "$(pick_src)" 480x270 "$(rand_dur 40 80)"; done
for i in $(seq -w 1 12); do vgen "剧集/第二季" "S02E$i" "$(pick_src)" 480x270 "$(rand_dur 40 80)"; done
for i in $(seq -w 1 3); do vgen "剧集/特别篇" "SP$i" "$(pick_src)" 480x270 "$(rand_dur 60 100)"; done

# 课程（多层）
for k in $(seq -w 1 6); do
  for i in $(seq -w 1 8); do
    vgen "课程/第${k}课" "第${k}课-$i" "$(pick_src)" 480x270 "$(rand_dur 30 70)"
  done
done

# 纪录片（长文件名）
for i in $(seq -w 1 10); do
  vgen "纪录片" "纪录片 $i · 一部关于时间与空间的非常长的标题用来测试两行截断" "$(pick_src)" 480x270 "$(rand_dur 60 120)"
done

# 混合比例
sizes=(480x270 270x480 360x360 630x270 480x360)
for i in $(seq -w 1 12); do
  vgen "混合比例" "混合 $i" "$(pick_src)" "${sizes[$((RANDOM % 5))]}" "$(rand_dur 15 50)"
done

# 空文件夹
mkdir -p "$OUT/Movies/空文件夹"

# 音频
for a in A B C; do
  for i in $(seq -w 1 12); do
    agen "专辑$a" "$a 专辑 第 $i 首" "$(rand_dur 40 240)"
  done
done
for i in $(seq -w 1 8); do agen "播客" "播客 第 $i 期" "$(rand_dur 600 1500)"; done
for i in $(seq -w 1 5); do agen "有声书" "有声书 第 $i 章" "$(rand_dur 900 1800)"; done
for i in $(seq -w 1 6); do agen "现场录音" "现场录音 $i" "$(rand_dur 30 120)"; done
for i in $(seq -w 1 5); do agen "" "单曲 $i" "$(rand_dur 45 200)"; done

echo "videos: $(find "$OUT/Movies" -name '*.mp4' | wc -l | tr -d ' ')"
echo "audios: $(find "$OUT/Music" -name '*.m4a' | wc -l | tr -d ' ')"
echo "folders: $(find "$OUT/Movies" "$OUT/Music" -type d | wc -l | tr -d ' ')"
du -sh "$OUT" | cut -f1
