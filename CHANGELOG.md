# Changelog

## 1.0.0.0 (BCU 0-5-8-13)

### R164 animation tools update

### English

- Animation editor: the new **Reverse** button plays the whole maanim backwards; easing, extra track header columns and names are preserved, and the change is undoable. **Unroll -1** expands every loop=-1 track into equivalent loop=1 keyframes up to a target total frame (defaults to the current animation length, 1–100000, undoable). The converters also fix the HTML tools' integer rounding drift, wrong phase for negative-start keys, and loss of extra columns/names.
- Range controls: a **Clear** button beside Auto resets the range to `[0,0]`. A range with 0 as one endpoint (`[0,x]` or `[-x,0]`) now fills the range box instead of drawing only one boundary line.
- Judge-line / axis mode: the red frame below the red axis line is now drawn red; it previously inherited the background colour and disappeared. Applied to both the University fork and Yuna's Animation Workshop.
- All new labels are translated in the 10 bundled languages.

### 繁體中文

- 動畫編輯器新增「倒放」：整段 maanim 依播放順序倒放，保留 easing、軌道額外欄位與名稱，可撤銷。新增「展開 -1」：把所有 loop=-1 軌道展開成等價的 loop=1 關鍵影格；可指定目標總幀數（預設為目前動畫總長，範圍 1–100000，可撤銷）。轉換器同時修正 HTML 工具的整數截斷誤差、負起始影格相位偏移，以及額外欄位／名稱遺失。
- 射程控制：新增「清空」按鈕，把射程還原為 `[0,0]`；端點含 0 的範圍（`[0,x]`、`[-x,0]`）現在會填入範圍方塊，不再只畫一條邊界線。
- 判定線／座標軸模式：紅線下方的紅色框線現在會正確以紅色繪製（先前在設定顏色前就畫出，繼承背景色而看不見）。主整合包與 Yuna's Animation Workshop 同步修正。
- 新增的標籤皆已翻譯（10 個語系）。

### English

Base package updated from BCU 0-5-8-11 to BCU 0-5-8-13 (upstream 0.7.24.0 / MainBCU.ver 50813). The animation tools and their behavior are unchanged; existing saves and workspace animations continue to work. The offline base still omits the online update/download classes. The new INTERFERENCE effect's animation files are not shipped with the upstream 0-5-8-13 release; when they are missing, the effect falls back to the existing Up animation. The program window title now stays in English regardless of the interface language. The easing preview now starts at negative raw keyframes instead of clamping them to frame 0. Saving `user/config.json` now keeps main-fork-only settings (multi-line battle, physics, HP display, and the other University fork fields) when both versions share a pack.

### 繁體中文

底包由 BCU 0-5-8-11 更新至 BCU 0-5-8-13（上游 0.7.24.0／MainBCU.ver 50813）。動畫工具與行為不變，既有存檔與 workspace 動畫可繼續使用；離線底包同樣不含線上更新／下載類別。上游 0-5-8-13 未附新 INTERFERENCE 效果的動畫檔，缺少時會退回既有 Up 效果。程式視窗標題固定使用英文，不隨介面語言變更。easing 預覽現在會從負的原始起始影格開始，不再截成第 0 幀。儲存 `user/config.json` 時會保留主整合包專屬設定（多排戰鬥、物理、HP 顯示等 University fork 欄位），共用整合包時不再覆寫掉主 fork 設定。

## 1.0.0.0 (BCU 0-5-8-11)

### English

First release of Yuna's Animation Workshop, based on BCU 0-5-8-11. The animation side gets the most attention: Animation Lab, reworked sprite/model/animation editors with a multi-track timeline, easing preview and batch tools, PNG/GIF export (including effect animations), animation repair, compatibility checks and a data-pack health check. The usual animation quirks are fixed too, and everything from the game outside animation is left alone. Icon mode now starts on a white background, with a colour button next to it for picking something else.

### 繁體中文

Yuna's Animation Workshop 的第一個版本，以 BCU 0-5-8-11 為底。這次主要動畫相關的東西：Animation Lab、整理過的圖切／模型／動畫編輯器（多軌時間軸、Easing 預覽、批次工具）、PNG／GIF 匯出（含特效動畫）、動畫修復、相容性檢查和資料包健康檢查。順手修了一些動畫的老毛病，動畫以外的遊戲內容都沒有動。圖標模式現在預設白底，旁邊多了一顆按鈕可以換色。
