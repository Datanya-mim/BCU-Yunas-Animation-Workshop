# Changelog

## 1.0.0.0 (BCU 0-5-8-13)

### R187/R188 imgcut Advanced subpage, alpha threshold, and JOGL preview fix

### English

- **R187 imgcut editor**: synced the Advanced subpage (auto-frame transparent parts by connected component with min W×H and Y→X / X→Y order; dense repack with optional transparent-edge trim and gap, preserving cut count/order/names and part IDs while shifting pivots; rebuild a flat mamodel; reframe existing parts while keeping IDs and animations), plus `ID ▲` / `ID ▼` order buttons, sprite undo/redo and the three-column layout.
- **R188 alpha threshold**: auto-frame and reframe now accept an alpha threshold (0–255, default 1). Pixels with alpha below the threshold are ignored; 0 counts every pixel (a fully transparent image becomes one full-canvas box), 1 ignores only fully transparent pixels (the old behaviour). Out-of-range values clamp to 0–255; invalid input falls back to 1. The Advanced subpage adds the localized `imgcutadv_alpha` field.
- **JOGL preview fix**: Yuna's `GLCstd` now extends `GLJPanel` instead of the heavyweight `GLCanvas`; `ResManager` clamps textures to the edge to stop atlas bleed; lightweight preview mouse routing (from University R168) keeps editor pan, part drag and wheel zoom working. This fixes JOGL previews not taking effect or freezing under window capture on Windows 11 24H2+.
- Verification: YunaSmoke13 **70/70**, YunaJoglProbe **18/18** on Java 8 and Java 17, YunaR188Probe **77/77**, YunaR182Probe **23/23**, YunaR183Probe **14/14**, YunaConfigPreserveCheck **PASS**, LoadAll **874/874**. JAR 3,368,163 bytes, SHA-256 `FEF9283DF7163D3AFDBF24DA1F0136F89E212E345A4568E67BFDE0770C427E0C`.

### 繁體中文

- **R187 imgcut 編輯器**：同步「進階」子頁（自動框選透明連通零件，支援最小寬×高與 Y→X／X→Y 排序；可裁透明邊與設定間距的密集重排，保留切圖數／順序／名稱與部件 ID 並同步 pivot；自動重組平坦 mamodel；保留 ID 與動畫的重框）、`ID ▲`／`ID ▼` 上下移動、sprite 撤銷／重做與三欄版面。
- **R188 透明度門檻**：自動框選與自動重框新增透明度門檻（0–255，預設 1）；低於門檻的像素會被忽略。0 會把整張圖算進去（全透明圖得到一個整張畫布大小的框），1 只忽略完全透明像素（舊行為）。超出範圍的值夾到 0–255，無效輸入回到 1；進階子頁新增對應語言欄位 `imgcutadv_alpha`。
- **JOGL 預覽修正**：Yuna 的 `GLCstd` 由重量級 `GLCanvas` 改為 `GLJPanel`；`ResManager` 將紋理邊緣夾住，避免圖集取樣串色；並同步 University R168 的輕量預覽滑鼠事件路由，讓編輯器平移、部件拖曳與滾輪縮放維持正常。這修正 JOGL 預覽未生效或在 Windows 11 24H2+ 視窗擷取下卡住的問題。
- 驗證：YunaSmoke13 **70/70**、YunaJoglProbe 在 Java 8 與 Java 17 皆 **18/18**、YunaR188Probe **77/77**、YunaR182Probe **23/23**、YunaR183Probe **14/14**、YunaConfigPreserveCheck **PASS**、LoadAll **874/874**。JAR 3,368,163 bytes，SHA-256 `FEF9283DF7163D3AFDBF24DA1F0136F89E212E345A4568E67BFDE0770C427E0C`。

### R183 First = Last button (last keyframe value matches first keyframe)

### English

- **New**: the Animation editor toolbar (below **Finite → -1**) adds a **First = Last** button. For every selected part track (all tracks of the animation when no part row is selected) it copies the first keyframe's value into the last keyframe. Only the value column changes: the last frame position, easing, In/Out, part header ints and name stay untouched.
- Tracks with fewer than two keyframes or an already matching last value are skipped; if nothing can be applied a message is shown. The action is undoable, disabled in original-animation mode, and refreshes the preview and timeline dialog. Useful for closing a loop, especially after Finite → -1 full-length padding.
- Verification: YunaSmoke13 **70/70**, YunaR182Probe **23/23**, YunaR183Probe **14/14**, YunaConfigPreserveCheck **PASS**, LoadAll **864/864**. YunaJoglProbe remains blocked by this desktop's OpenGL configuration (the unmodified R177 JAR fails identically). JAR 3,340,918 bytes, SHA-256 `E5232AEB1D52EFE4BB8E2C525B96D6F5451E5672397C1D10744165C8A4C0B4C3`.

### 繁體中文

- **新增**：動畫編輯器工具列（「有限 → -1」下方）新增 **「首尾同值」** 按鈕。對選取的部件軌道（未選取部件列時為目前動畫全部軌道），把第一個關鍵幀的數值複製到最後一個關鍵幀；只改「數值」欄，最後幀的影格位置、Easing、In/Out、部件標頭與名稱維持不變。
- 只有一個關鍵幀、空軌道或首尾數值已相同的軌道會略過；全部無可套用時顯示提示。操作可撤銷、原版動畫模式停用，完成後刷新預覽與時間軸對話框。適合閉合循環，特別是在「有限 → -1」全長補齊之後。
- 驗證：YunaSmoke13 **70/70**、YunaR182Probe **23/23**、YunaR183Probe **14/14**、YunaConfigPreserveCheck **PASS**、LoadAll **864/864**。YunaJoglProbe 仍受此桌面 OpenGL 設定限制（未修改的 R177 同樣失敗）。JAR 3,340,918 bytes，SHA-256 `E5232AEB1D52EFE4BB8E2C525B96D6F5451E5672397C1D10744165C8A4C0B4C3`。

### R182 animation editor: full-cycle finite → -1, .5-frame snap setting, existing-key reveal

### English

- **Fix**: **Finite → -1** no longer folds clean cycles to differing short periods or flips one-shot tracks without padding. Every converted finite track treats its original portion as one complete loop and is padded/baked through the same animation end frame E (`ma.max`): normal tracks keep their keys/easing with an end pin at E; special tracks (`loop>1`, non-zero `off`, late first key, irregular keys) are baked from actual playback over 0..E. All converted tracks become `loop=-1` ending at E, so every part shares the same loop period and stays in sync from the second cycle onward. Selected row scope, headers/names, untouched tracks and already `-1` tracks are unchanged; undoable and idempotent.
- **New setting**: right-drag on a fractional/half frame now snaps to the previous integer by default (337.5→337). The Animation Production page adds "Right-drag on half frames: snap to next integer frame (off = previous)" (`animDragSnapNext`, default off); on, 337.5→338. Integer frames are unchanged and loop wrapping is applied after snapping.
- **Fix**: right-pressing an existing keyframe immediately reveals it in the right-hand keyframe table even without a value change; reveals also work when the part table was stale or the part row was scrolled off-screen. Both the Animation and Advanced editors are fixed.
- Verification: real MMT-Fenrir idle (572 tracks, E=482) and attack (571 tracks, E=146) copies match before/after playback and all cycles are synchronised; YunaSmoke13 **70/70**, YunaR182Probe **23/23**, YunaConfigPreserveCheck **PASS**, LoadAll **864/864**. YunaJoglProbe remains blocked by this desktop's OpenGL configuration (the unmodified R177 JAR fails identically). JAR 3,338,590 bytes, SHA-256 `CD7417569BFF9C5FFB739734CF7D3CDF16C2DE832BC7238B929B2A881DE9B523`.

### 繁體中文

- **修正**：**「有限 → -1」**不再把乾淨循環收合成不同短週期，也不再只改 loop 而不補齊。每條被轉換的有限軌道都會把原本部分當作一個完整循環，自動補齊或烘焙到動畫結尾的同一影格 E（`ma.max`）：一般軌道保留原關鍵影格與 easing 並在 E 補上末端關鍵影格；特殊軌道（`loop>1`、非零 `off`、首幀不在 0、不規則關鍵影格）以實際播放取樣烘焙到 0..E。全部轉為 `loop=-1` 且止於 E，所有部件因此共用同一循環週期，第二輪起保持同步。選取列範圍、部件欄位／名稱、未選軌道與原本已 `-1` 的軌道不變；可撤銷、重複點擊為 no-op。
- **新增設定**：右鍵拖曳在小數／半幀預設改取上一個整數幀（337.5→337）。「動畫製作」設定頁新增「右鍵拖曳半幀：取到下一個整數幀（關閉＝上一個）」（`animDragSnapNext`，預設關閉）；開啟後 337.5→338。整數幀不變，循環限制仍於吸附後套用。
- **修正**：右鍵按下既有關鍵幀時，即使尚未改值也會立即在右側關鍵影格表選取並捲動到該列；亦修正部件表未同步、部件列捲出畫面等情況。動畫與進階編輯器同步修正。
- 驗證：以目前 MMT-芬里爾 idle（572 軌、E=482）與 attack（571 軌、E=146）複本確認轉換前後播放一致且所有循環同步；YunaSmoke13 **70/70**、YunaR182Probe **23/23**、YunaConfigPreserveCheck **PASS**、LoadAll **864/864**。YunaJoglProbe 仍受此桌面 OpenGL 設定限制（未修改的 R177 同樣失敗）。JAR 3,338,590 bytes，SHA-256 `CD7417569BFF9C5FFB739734CF7D3CDF16C2DE832BC7238B929B2A881DE9B523`。

### R181 animation editor right-drag fix, target reveal and finite loop → -1

### English

- **Fix**: right-dragging angle/size in the Animation and Advanced editors no longer jumps. The drag now starts from the raw keyframe value (`AnimTimeTools.rawValueAt`, replaying wrap/repeat/interpolation) instead of the rendered `EPart` value, rotates around the preview origin `(w/2, 3h/4)` and maps effective frames to raw frames for tracks with a non-zero `Part.off`. Left-drag, wheel, Ctrl/Shift and undo behave as before.
- **New**: after right-drag inserts an intermediate keyframe or edits the current frame, the right-hand keyframe table selects and scrolls to the target row (and the part row when needed).
- **New**: **Finite → -1** button below **Unroll -1** converts finite loops (`loop≠-1`) to `loop=-1`, optionally scoped to selected part rows. Clean repeated cycles produced by Unroll -1 are folded back to one cycle only after verifying identical played values over the full expansion; other tracks keep all keys. Undoable; disabled in original-animation mode; 3 new locale keys in 10 languages.
- Verification: YunaSmoke13 **70/70**, YunaR181Probe **24/24**, YunaConfigPreserveCheck **PASS**, LoadAll **864/864**. YunaJoglProbe could not start because this desktop's OpenGL configuration fails at `GLCanvas` creation (`GLException: Unable to determine GraphicsConfiguration`); the unmodified R177 JAR fails identically in this environment, so this is not caused by the editor changes. JAR 3,335,055 bytes, SHA-256 `51E6F962DD7CEAD6962EF9A46F1566EA6FBE4B704C171239BDEBA7A1F97E2B44`.

### 繁體中文

- **修正**：動畫與進階編輯器右鍵拖曳角度／大小不再跳值。拖曳改以原始關鍵影格值為基準（`AnimTimeTools.rawValueAt`，重播 wrap/repeat/interpolation），不再使用渲染後的 `EPart` 值；角度改以預覽原點 `(w/2, 3h/4)` 計算，並為 `Part.off` 非零的軌道把有效影格換算成原始影格。左鍵拖曳、滾輪、Ctrl／Shift 與復原行為不變。
- **新增**：右鍵拖曳插入中間幀或修改目前影格後，右側關鍵影格表會自動選取並捲動到目標列（需要時同時選取部件列）。
- **新增**：時間軸在「展開 -1」下方新增「有限 → -1」，把有限循環（`loop≠-1`）轉成 `loop=-1`，有選取部件列時只套用選取列。由「展開 -1」產生的乾淨重複週期會先逐幀驗證整個展開範圍的播放值完全相同，才收合回單一週期；其他軌道保留所有關鍵影格。可撤銷、原版動畫模式停用、10 語系新增 3 個 key。
- 驗證：YunaSmoke13 **70/70**、YunaR181Probe **24/24**、YunaConfigPreserveCheck **PASS**、LoadAll **864/864**。YunaJoglProbe 因此桌面 OpenGL 設定於建立 `GLCanvas` 時失敗（`GLException: Unable to determine GraphicsConfiguration`）；未修改的 R177 JAR 在同環境同樣失敗，並非本次編輯器改動造成。JAR 3,335,055 bytes，SHA-256 `51E6F962DD7CEAD6962EF9A46F1566EA6FBE4B704C171239BDEBA7A1F97E2B44`。

### R177 robust animation rename/delete folder cleanup

### English

- **Fix**: renaming a workspace animation could show `failed to delete animation: _local/<old name>` even though the new folder had already been written and the rename had succeeded. On Windows the old folder can be momentarily busy (preview image reads, indexing); the old code deleted it with a noisy `SourceAnimSaver.delete`, which failed when only the empty directory itself was still locked. The rename now moves the old folder out of the animation tree into `_local/.trash` with retries and cleans it in the background; if it cannot be moved, it retries an in-place delete. The old name disappears immediately and no misleading error box is shown. The old sprite cache is invalidated before cleanup.
- **Delete / localize** use the same quiet retirement path instead of the noisy delete helper, so they also survive a transient directory lock. Genuine cleanup failures are logged to stderr as a warning. No localization keys, animation data or save format changed; version remains 1.0.0.0.
- Verification: YunaSmoke13 **70/70** (new folder-retirement check), YunaConfigPreserveCheck **PASS**, YunaJoglProbe **18/18**, LoadAll **864/864**. JAR 3,329,481 bytes, SHA-256 `B7CC19AE7769DEFEC124C1ADEFDAAF9BA2A495AC1BD8238C1590CE36F17E2BC2`.

### 繁體中文

- **修正**：重新命名 workspace 動畫時，即使新資料夾已寫入且改名成功，仍可能跳出 `failed to delete animation: _local/<舊名稱>`。Windows 上舊資料夾可能暫時被佔用（預覽讀圖、索引等），舊程式用會彈窗的 `SourceAnimSaver.delete` 刪除，只剩空目錄被鎖住時就失敗。現在改名會先以重試把舊資料夾移到動畫清單外的 `_local/.trash`，再於背景清理；若無法搬移，才重試原地刪除。舊名稱會立即消失，不再顯示誤導性錯誤框；清理前也會先讓舊 sprite 快取失效。
- **刪除／localize** 也改用同一套安靜清理流程，不再使用會彈窗的刪除 helper，因此也能撐過暫時的目錄鎖定。真正清理失敗時只會在 stderr 記錄警告。未新增語言 key、未改動畫資料或存檔格式；版本維持 1.0.0.0。
- 驗證：YunaSmoke13 **70/70**（新增資料夾清理檢查）、YunaConfigPreserveCheck **PASS**、YunaJoglProbe **18/18**、LoadAll **864/864**。JAR 3,329,481 bytes，SHA-256 `B7CC19AE7769DEFEC124C1ADEFDAAF9BA2A495AC1BD8238C1590CE36F17E2BC2`。

### R176 batch fields apply on Enter or button click after confirmation

### English

- **Fix**: in both animation editors, the Add Start Frames / Add to Values / Trim fields only ran on a permanent focus loss, and pressing Enter produces the temporary focus-lost event these handlers ignored; the labels beside them were plain labels with no click handler. They are now real buttons: enter a value and press Enter, or click the adjacent button, and the existing confirmation popup appears; OK applies once, Cancel changes nothing. Buttons are disabled when no part is selected, and each apply remains one undo step.
- **Shift Parts / speed**: Advanced editor **Shift Parts** now asks for confirmation on Enter or click (previously the button applied immediately and Enter did nothing). The **speed %** field also accepts Enter for its existing confirmation while leaving the field still works, without double prompts.
- Batch mutations now use shared `AnimBatchOps` helpers; existing frame, selection and startup-key rules are unchanged. No new localization keys, no animation or save-format changes; version remains 1.0.0.0.
- Verification: YunaSmoke13 **69/69** (batch helper behavior plus button-type and method checks), YunaConfigPreserveCheck **PASS**, YunaJoglProbe **18/18**, LoadAll **864/864**. JAR 3,327,958 bytes, SHA-256 `9C0FF1B119227349CFA53794EFA3A0D69D8A2520F3AB6D918C00E9D603ADA1A2`.

### 繁體中文

- **修正**：兩個動畫編輯器的「加起始幀／加數值／裁切」原本只綁在永久失焦事件，而按 Enter 產生的是臨時失焦事件、會被處理函式忽略；旁邊看似按鈕的標籤其實沒有點擊監聽。現在三者都是真正的按鈕：輸入數值後按 Enter，或直接點擊旁邊按鈕，就會跳出原本的確認彈窗，按確認套用一次、取消不改動。未選取部件時按鈕停用；每次套用仍是一筆 undo。
- **平移部件／速度**：進階編輯器的「平移部件」現在按 Enter 或點擊按鈕都會先確認再套用（原本按鈕立即套用、Enter 無效）。「速度 %」欄位按 Enter 也可觸發原本的確認，離開欄位照常套用且不會重複彈窗。
- 批次運算改由 `AnimBatchOps` 共用；既有影格、選取範圍與起始鍵規則不變。未新增語言 key，未改動畫或存檔格式；版本維持 1.0.0.0。
- 驗證：YunaSmoke13 **69/69**（批次 helper 行為與按鈕型別／方法檢查）、YunaConfigPreserveCheck **PASS**、YunaJoglProbe **18/18**、LoadAll **864/864**。JAR 3,327,958 bytes，SHA-256 `9C0FF1B119227349CFA53794EFA3A0D69D8A2520F3AB6D918C00E9D603ADA1A2`。

### R175 range-only timeline extend/shorten + wrap-safe timeline toolbar

### English

- **Range-only time stretch**: the multi-lane timeline now has a **Range** row. Type start/end frames and a multiplier above 1, then press **Extend** or **Shorten**; or Shift+drag the ruler to pick the range; or select keyframes and press **From keys** to fill the earliest/latest selected frames. Only keyframes inside the range are rescaled; later keyframes shift by the same duration delta, and earlier keys stay put. Values, easing, part names, loop counts and other tracks are untouched. Extending/shortening always changes the range by at least one frame; a shortening that would round keyframes onto the same frame is rejected without changing anything. One undo entry per operation.
- **Timeline toolbar layout**: the toolbar wraps by available width and grows in height, so Lint/Close no longer land on top of the row below when the window is narrow. The 1500 px default shows three clean rows (edit tools / scale + easing + lint + close / range).
- Ten-language labels, tooltips and messages added (`tlrange`, `tlrangemul`, `tlrangeextend`, `tlrangeshrink`, `tlrangefromsel`, `tlrangehint`, `tlrangebad`, `tlrangeoverlap`, `tlrangeempty`, `tlrangeok`), plus an updated timeline hint. No animation, project or save-format changes; version remains 1.0.0.0.
- Verification: YunaSmoke13 **67/67** (10–20f ×2 → 10–30f with tail 30→40, then ×0.5 back; dialog fields and stretch API present), YunaConfigPreserveCheck **PASS**, YunaJoglProbe **18/18**, LoadAll **864/864**. JAR 3,327,272 bytes, SHA-256 `C2C2269DDDF74AAD5CB0038C9EE30D98B0F42D41420A46198E87512B78BFC1A9`.

### 繁體中文

- **區間倍率縮放**：多軌時間軸新增「區間」工具列：輸入開始／結束幀與大於 1 的倍率後按「延長」或「縮短」；也可在尺標上 Shift+拖曳選取，或選取關鍵影格後按「從選取」帶入最早／最晚選取幀。只縮放區間內的關鍵影格，之後的關鍵影格整體平移，之前的不動；數值、easing、部件名稱、loop 次數與其他軌道不變。每次至少改變 1 幀；縮短若會令關鍵影格捨入到同一幀，整次修改會被拒絕，不會只改一半。一次操作一筆 undo。
- **工具列排版**：工具列依可用寬度自動換行並增高，縮小視窗時「語意檢查／關閉」不再壓到下一列；1500 px 預設為三列（編輯工具／縮放＋easing＋檢查＋關閉／區間）。
- 十語系新增 10 個 key（`tlrange`、`tlrangemul`、`tlrangeextend`、`tlrangeshrink`、`tlrangefromsel`、`tlrangehint`、`tlrangebad`、`tlrangeoverlap`、`tlrangeempty`、`tlrangeok`），並更新時間軸提示；未改動畫、專案或存檔格式；版本維持 1.0.0.0。
- 驗證：YunaSmoke13 **67/67**（10–20f ×2 → 10–30f，尾端 30→40；再 ×0.5 還原；對話框欄位與縮放 API）、YunaConfigPreserveCheck **PASS**、YunaJoglProbe **18/18**、LoadAll **864/864**。JAR 3,327,272 bytes，SHA-256 `C2C2269DDDF74AAD5CB0038C9EE30D98B0F42D41420A46198E87512B78BFC1A9`。

### R174 optional multi-attack one-click export + JOGL entry fix on Java 9+

### English

- **One-click multi-attack GIFs**: when an animation has more than one attack (attack, attack 2 ... attack 10), the PNG/GIF export dialog now shows an optional **Multi-attack** row (all unchecked by default). With nothing checked, **One-click cycle GIF** exports only the current state. Check one or more attacks to export exactly those attacks, one seamless-cycle GIF each, using the current transparency, canvas and scale settings at 30 fps.
- **JOGL on Java 9+**: JOGL's native canvases need module exports that a plain `-jar` launch does not pass on Windows, so Java 17 failed with `GLException: Unable to determine GraphicsConfiguration` when opening JOGL previews. The JAR now starts through `main.YunaMain`: Java 8 launches directly, while Java 9+ automatically relaunches the same JAR once with the required `--add-exports` flags. Tests/probes launched via classpath are not relaunched; `-Dbcu.noYunaJoglRelaunch` disables it.
- Ten-language labels, tooltips and help updated (two new keys: `animlabgifmultiattack`, `animlabgifmultiattacktip`). No animation, project or save-format changes; version remains 1.0.0.0.
- Verification: YunaSmoke13 **65/65** (multi-attack dialog/export with an 8-attack fixture; entry wrapper), YunaConfigPreserveCheck **PASS**, YunaJoglProbe **18/18**, LoadAll **859/859**. Java 17: without flags the Lab preview failed, with flags it passed, and the new JAR launched via `java -jar` automatically relaunched with the four `--add-exports` flags and opened the Yuna window; Java 8 launched directly without relaunch. JAR 3,314,362 bytes, SHA-256 `765AC5CA01686A693519E15227BEE77854D2D1D7676527B58B0CB1012AA5D897`.

### 繁體中文

- **一鍵多攻擊 GIF**：動畫有兩個以上攻擊（attack、attack 2…attack 10）時，匯出 PNG／GIF 對話框新增「多攻擊（可不選）」勾選列，預設全部不選。完全不選時，「一鍵一週期 GIF」只匯出目前狀態；勾選一或多個攻擊後，一鍵為每個所選攻擊各輸出一段完整無縫循環 GIF，沿用目前透明底、畫布與縮放設定，30 fps。
- **Java 9+ 的 JOGL**：JOGL 原生畫布需要 `--add-exports`，單純 `-jar` 啟動不會傳入，Java 17 開 JOGL 預覽時會抛 `GLException: Unable to determine GraphicsConfiguration`。Yuna JAR 改用 `main.YunaMain` 入口：Java 8 直接啟動；Java 9+ 自動以相同 JAR 重啟一次並帶上所需 `--add-exports`。以 classpath 啟動的測試／探針不重啟；`-Dbcu.noYunaJoglRelaunch` 可停用。
- 十語系標籤、工具提示與說明同步更新（新增 2 個 key：`animlabgifmultiattack`、`animlabgifmultiattacktip`）；未改動畫、專案或存檔格式；版本維持 1.0.0.0。
- 驗證：YunaSmoke13 **65/65**（8 攻擊 fixture 的多攻擊 UI／匯出；入口 wrapper）、YunaConfigPreserveCheck **PASS**、YunaJoglProbe **18/18**、LoadAll **859/859**。Java 17：無參數時 Lab 預覽失敗，帶參數通過；新 JAR 以 `java -jar` 啟動會自動帶四個 `--add-exports` 重啟並開啟 Yuna 視窗；Java 8 直接啟動不重啟。JAR 3,314,362 bytes，SHA-256 `765AC5CA01686A693519E15227BEE77854D2D1D7676527B58B0CB1012AA5D897`。

### R173 export dialog cleanup + optional all-states frame cap

### English

- **Export dialog**: removed the multi-paragraph help card that filled the window and pushed the right-hand preview, state/preset selectors, canvas size and character scale out of view. A **Usage guide** button now opens a short 4-paragraph popup on demand (wrapped at 600 px). The dialog stays 1320x700 (minimum 1180x620) and shows the preview and every control.
- **All-states frame cap**: new **All states GIF ≤ 300 / 1200 frames** checkbox, off by default. When off, every state exports its full seamless cycle with no per-state or total cap; when on, each state is capped at 300 frames and the total at 1200 while every state keeps at least one frame.
- Help text and tooltips shortened in all 10 languages; external pack language files updated. No animation, project or save-format changes; version remains 1.0.0.0.
- Verification: YunaSmoke13 **61/61** (565-frame default vs 464-frame capped export, limit helper, compact dialog and 600 px help wrapping), YunaConfigPreserveCheck **PASS**, LoadAll **858/858**. JAR 3,308,266 bytes, SHA-256 `3C7B1B8C3A2DBD7BA55C3FC6CFECA06DD6FD78DFD6674D8F8C23748D271C5EF7`.

### 繁體中文

- **匯出對話框**：移除佔滿版面、把右側預覽與狀態／預設、畫布尺寸、角色縮放擠出畫面的多段說明卡。左下新增「使用說明」按鈕，按需開啟 4 段精簡說明（600 px 換行）；視窗維持 1320×700（最小 1180×620），預覽與所有控制項完整顯示。
- **全部狀態幀數上限**：新增「全部狀態 GIF ≤ 300 / 1200 幀」核取方塊，預設關閉。關閉時每個狀態匯出完整無縫循環，不設每狀態或合計上限；開啟時每狀態最多 300 幀、合計最多 1200 幀，並保留所有狀態（至少 1 幀）。
- 十語系說明與工具提示同步精簡，整合包語言檔一併更新；未改動動畫、專案或存檔格式，版本維持 1.0.0.0。
- 驗證：YunaSmoke13 **61/61**（565 幀預設完整輸出／464 幀上限、上限 helper、對話框與 600 px 說明換行）、YunaConfigPreserveCheck **PASS**、LoadAll **858/858**。JAR 3,308,266 bytes，SHA-256 `3C7B1B8C3A2DBD7BA55C3FC6CFECA06DD6FD78DFD6674D8F8C23748D271C5EF7`。

### University animation system sync (R166/R167/R169/R171)

### English

- **JOGL previews**: with JOGL and the GL image pipeline enabled, the animation/model editors and Animation Lab render live previews on the GPU; with JOGL off or GL creation failing they keep the software preview. The GL previews support onion skin (reference frame, keyframes, previous/next frames, alpha and counts), and the Lab keeps its five backgrounds, zoom, axis and bounds overlays.
- **Large previews**: the AbViewPage list/export buttons and DIYViewPage background/confirm buttons no longer overlap the list or the large preview.
- **Large animations**: large `sprite.png` sheets are decoded once into a bounded 256 MB soft-reference cache, converted to ARGB_PRE with a bulk Graphics2D blit, shared by the editors/Lab/battle, invalidated on save/delete/rename/localize, and preloaded in the background at startup. `AnimCE.load()` no longer pushes a second `initial` undo snapshot, and image recolouring works on a clone instead of the shared cached pixels.
- **Preview debug overlay**: "Show Time cost in animation/model preview" is a separate switch in Animation production settings (off by default), independent of Show coordinate axis; it covers the editor and ViewBox previews.
- Not ported: R168 (mouse-routing fix for University's lightweight GLJPanel; Yuna keeps a native GLCanvas, so the existing event checks already work) and R172 (battle pause/Bandicam). The R166 in-battle Time cost switch is also University-only.
- No mamodel/maanim/imgcut, pack export or save format changes; version remains 1.0.0.0.
- Verification: YunaSmoke13 **57/57**, YunaConfigPreserveCheck **PASS**, LoadAll **858/858**; Java 8 + JOGL 2.5 real-window probe **18/18** (GLAnimBox onion diff, Lab GLPreview with axis/bounds, GLModelBox); R171 large-sprite probe **8/8** (MMT-静 load about 0.84 s, shared cache unchanged after recolour). JAR 3,315,751 bytes, SHA-256 `D7E0325D27ACFFEC4EDC172CFD708026D761508F48D6D62CC70195EB24D79884`.

### 繁體中文

- **JOGL 預覽**：開啟 JOGL 且圖片管線為 GLIB 時，動畫／模型編輯器與 Animation Lab 的即時預覽改用 GPU；JOGL 關閉或 GL 建立失敗時維持軟體預覽。GL 預覽支援洋蔥皮（參考幀、關鍵影格、前後影格、透明度與張數），實驗室維持五種背景、縮放、軸線與邊界疊加。
- **大畫面預覽**：AbViewPage 的清單／匯出鈕與 DIYViewPage 的背景色／確認鈕不再壓到清單或大畫面預覽。
- **大型動畫**：大型 `sprite.png` 只解碼一次，放進預設 256 MB 的 SoftReference 有界快取，以 Graphics2D 批次轉成 ARGB_PRE，供編輯器／實驗室／戰鬥共用；儲存、刪除、改名、另存時主動失效，並在啟動時背景預熱。`AnimCE.load()` 不再重複建立第二份 `initial` 復原快照；重新上色改在複製影像上操作，不再污染共享快取像素。
- **預覽除錯顯示**：動畫製作設定新增「動畫／模型預覽顯示 Time cost」獨立開關（預設關閉），與「顯示座標軸」分開，套用於編輯器與 ViewBox 預覽。
- 未移植：R168（University 輕量 GLJPanel 的滑鼠路由修正；Yuna 維持原生 GLCanvas，既有事件判斷已可用）與 R172（戰鬥暫停／Bandicam）。R166 的局內戰鬥 Time cost 開關亦屬 University 專用。
- 未改 mamodel／maanim／imgcut、pack 匯出或存檔格式；版本維持 1.0.0.0。
- 驗證：YunaSmoke13 **57/57**、YunaConfigPreserveCheck **PASS**、LoadAll **858/858**；Java 8＋JOGL 2.5 實機探針 **18/18**（GLAnimBox 洋蔥皮差異、Lab GLPreview 軸線／邊界、GLModelBox）；R171 大型圖探針 **8/8**（MMT-静 載入約 0.84 秒、重新上色後共享快取不變）。JAR 3,315,751 bytes，SHA-256 `D7E0325D27ACFFEC4EDC172CFD708026D761508F48D6D62CC70195EB24D79884`。

### R170 model branch copy

### English

- Model editor: a new **Copy branch** button duplicates the selected part together with all of its child parts. Every related track in every animation state (including extra attack animations) is cloned, and original/copied part indices, parent links and parent-property keyframe values are remapped automatically.
- A dialog offers **Insert here (after branch)** or **Copy to end**. The button is enabled only for one selected non-base part; the copied branch is selected afterwards and the change is undoable. Preview hide/solo/lock flags follow their original parts.
- The seven new labels are translated in all 10 bundled languages. The mamodel / maanim format is unchanged.

### 繁體中文

- 模型編輯器新增「複製分支」按鈕：複製所選零件及其下所有子零件，並把所有動畫狀態（含額外攻擊動畫）中對應的相關軌道一併複製；原零件與複製零件的索引、父子關係及父屬性關鍵影格會自動重映射。
- 對話框可選擇「直接插入（原分支之後）」或「複製到最後」。僅單選一個非基準零件時按鈕可用；複製完成後會選取新分支，且可撤銷。預覽的隱藏／單獨顯示／鎖定狀態會跟隨原零件。
- 七個新標籤已翻譯為 10 種語系；mamodel／maanim 格式不變。
- 驗證：YunaSmoke13 40/40、YunaConfigPreserveCheck PASS、LoadAll 854/854；未改動任何動畫或 pack 匯出格式。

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
