# Bell sounds

`make_gongs.py` and `make_transitions.py` generate the app's original bell sounds (numpy + scipy): the full bell sound (`gong-b-bowl`) and the soft bell sound (`change-1-soft`).
They are converted to `app/src/main/res/raw/bowl_start.ogg` and `bowl_change.ogg` with `ffmpeg -i <file> -ac 1 -c:a libvorbis -q:a 4 <out>.ogg`.
Then `design/tools/sounds/make_ios.sh` writes the iPhone copies, `iosApp/Sounds/bowl_start.caf` and `bowl_change.caf`, from those two .ogg files. iPhone cannot play .ogg.
