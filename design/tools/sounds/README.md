# Bowl sounds

`make_gongs.py` and `make_transitions.py` generate the app's original singing-bowl sounds (numpy + scipy): the full bowl (`gong-b-bowl`) and the soft bowl (`change-1-soft`).
They are converted to `app/src/main/res/raw/bowl_start.ogg` and `bowl_change.ogg` with `ffmpeg -i <file> -ac 1 -c:a libvorbis -q:a 4 <out>.ogg`.
