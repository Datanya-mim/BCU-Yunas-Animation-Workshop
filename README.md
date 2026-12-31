# BCU 0-5-8-13 Yuna's Animation Workshop 1.0.0.0

**by Datanya**

## English

Yuna's Animation Workshop is a BCU 0-5-8-13 build made for working with animations. The main difference is in the animation tools.

Why the name? I don't really know either. It was originally going to be Yuria's Animation Workshop, but after thinking it over I went with Yuna's Animation Workshop.
For the record, no one on the dev team is named Yuna.
This was made to make animation work easier for everyone—and to save you some hassle.

Here's a quick rundown:

- **Animation Lab (currently, relatively speaking, maybe not much use)**: browse, search and play unit, enemy and workspace animations. It has frame stepping, speed and zoom controls, onion skin, bounds/axes, lint, compatibility checks and a simple profiler, plus PNG/GIF export.
- **Editors**: the Cut, Model, Animation and Advanced editors get a multi-track timeline, easing curves with live preview, keyframe copy/paste and nudging, drag-wrap, duplicate cleanup, undo/redo, playback speed and batch tools; the timeline can also scale only a selected time range by a multiplier (Shift+drag the ruler or type start/end frames, and later keys shift with it). Batch fields (Add Start Frames, Add to Values, Trim, Shift Parts, speed) now apply when you press Enter or click the adjacent button and confirm the popup. There are also settings for switching back to the vanilla animation tools, onion skin and drag-wrap. Icon mode switches to a white background automatically, with a button next to it if you want another colour. The animation editor also has whole-animation Reverse, loop=-1 → loop=1 Unroll, and a Clear button beside the range field.
- **R181 editor updates**: right-drag angle/size starts from raw keyframes and the preview origin (no more jumps); right-drag inserts/edits auto-select and scroll the target keyframe row; new **Finite → -1** button converts finite loops to `loop=-1` and folds clean Unroll -1 cycles back to one cycle (undoable).
- **R182 editor updates**: **Finite → -1** now pads/bakes every converted finite track into one full-length loop ending at the same frame (all parts share one period and stay in sync from the second cycle; no short-cycle folding); right-drag on half frames snaps to the previous integer by default, with an Animation Production setting for the next integer; right-pressing an existing keyframe immediately selects and scrolls to its row.
- **R183 editor update**: new **First = Last** button (below Finite → -1) copies each selected part track's first keyframe value to its last keyframe, keeping frame position/easing/other columns; all tracks when no part row is selected, undoable, skipped when fewer than two keys or already equal.
- **R187 imgcut editor update**: the Image Cut editor gains an **Advanced** subpage (auto-frame, dense repack, rebuild model, reframe keeping IDs), **ID ▲/▼** order buttons, sprite undo/redo and a three-column layout.
- **R188 alpha threshold**: auto-frame and reframe accept an **alpha threshold (0–255, default 1)** and ignore pixels below it (0 counts every pixel; 1 ignores only fully transparent pixels).
- **R188 JOGL fix**: previews now use a lightweight `GLJPanel` canvas with edge-clamped textures and lightweight mouse routing; this fixes JOGL mode not taking effect or freezing under window capture.
- **Model branch copy**: in the Model editor, select a part and press **Copy branch** to duplicate it with all child parts and every related track in every animation state. Choose to insert the copy right after the original branch or append it at the end; indices, parent links and parent-property keyframes are remapped automatically, and the change is undoable.
- **GPU previews and large animations**: with JOGL enabled, the animation/model editors and Animation Lab render through JOGL (onion skin, axis/bounds and the Lab's five backgrounds included); otherwise they fall back to the software canvas. Large workspace sprites are decoded once into a bounded cache and warmed in the background, and the preview Time cost overlay is a separate debug switch in Animation production settings. On Java 9+ the JAR automatically relaunches with the JOGL module exports. R188 fixes JOGL mode not taking effect or freezing under window capture: the canvas now uses `GLJPanel`, texture sampling is clamped at the edges, and lightweight preview mouse events are routed correctly.
- **Repair and checks**: fixes Black Sun's multi-hit animation names (like `maanim_attack1..9`), checks animation compatibility, and does lint and a data-pack health check.
- **Way better export**: PNG/GIF output (one cycle or a custom range, with canvas size and auto-fit options); effect animations export too, and one-click cycle can batch the selected attack animations.

Animation files stay in the original text format. There are also a few old bugs fixed: part names are kept on export, model settings are written back in six columns, undo history no longer grows without limit, and the editor layout, tooltips and translations have been cleaned up.

### Install

Okay, this really isn't much different from the original—after all, I only changed the animation side.
Back up your pack first (especially `user/` and your old JAR). Drop the JAR into the pack root, next to `BCU_lib/` and `assets/`, and start it. Existing saves and workspace animations work as they are. If the pack is shared with the main BCU University fork, Yuna keeps the main fork's extra settings when it saves `user/config.json`. Java 8 or newer is required.

- JAR: `BCU 0-5-8-13 Yuna's Animation Workshop.jar`
- Version: `1.0.0.0`
- SHA-256: `FEF9283DF7163D3AFDBF24DA1F0136F89E212E345A4568E67BFDE0770C427E0C`

## 繁體中文

Yuna's Animation Workshop 是以 BCU 0-5-8-13 為底做的動畫工具版。差別主要在動畫工具。
爲什麽要叫這個名字呢我也不知道，本來是要叫尤里亞的動畫工房的最後想想還是叫尤娜的動畫工房了
事先説明，製作組并沒有一個叫尤娜的人
製作這個是爲了方便大家做動畫，以及省得用

我稍微介紹一下：
- **實驗室（目前相對可能也許沒什麽屁用）**：瀏覽、搜尋與播放角色、敵人和 workspace 動畫。可以逐格、調速度和縮放，也有洋蔥皮、軸線／邊界、語意檢查、相容性檢查和簡單的效能測試，並支援 PNG／GIF 匯出。
- **編輯器**：圖切、模型、動畫與進階編輯器加入多軌時間軸、Easing 曲線即時預覽、關鍵影格複製／貼上／微調、拖曳換幀折返、重複幀整理、復原／重做、播放速度和批次工具；時間軸也能只延長／縮短選取的一段時間區間（倍數）：Shift+拖曳尺標或輸入起訖幀，之後的關鍵影格整體平移；批次欄位（加起始幀／加數值／裁切／平移部件／速度）現在可輸入數值後按 Enter 或點擊旁邊按鈕，在彈窗確認後套用；另外提供原版動畫工具開關、洋蔥皮與拖曳換幀設定。圖標模式會自動用白色背景，旁邊的按鈕可以改成其他顏色。動畫編輯器也新增整段倒放、loop=-1 → loop=1 展開，以及射程欄旁的清空按鈕。
- **R181 編輯器更新**：右鍵調角度／大小改以原始關鍵影格與預覽原點計算，不再跳值；右鍵插入或修改幀後自動選取並捲動右側目標列；新增「有限 → -1」可把有限循環轉成 `loop=-1`，並把乾淨的「展開 -1」重複週期收合回單一週期（可撤銷）。
- **R182 編輯器更新**：「有限 → -1」現在會把每條轉換的有限軌道補齊／烘焙成同一個結尾畫格的全長循環（所有部件共用同一週期，第二輪起同步；不再收合短週期）；右鍵拖曳在小數／半幀上預設取上一個整數幀，「動畫製作」設定可改取下一個整數幀；右鍵按下既有關鍵幀會立即選取並捲動到右側該列。
- **R183 編輯器更新**：新增「首尾同值」按鈕（位於「有限 → -1」下方），把選取部件軌道（未選取列時為全部軌道）第一個關鍵幀的數值複製到最後一個關鍵幀；保留影格位置、Easing 等欄位，可撤銷；少於兩個關鍵幀或首尾已相同則略過。
- **R187 imgcut 編輯器更新**：imgcut 編輯器新增「進階」子頁（自動框選、密集重排、重組模型、保留 ID 重框）、**ID ▲／▼** 上下移動、sprite 撤銷／重做，以及三欄版面。
- **R188 透明度門檻**：自動框選與自動重框新增「忽略透明度低於」選項（0–255，預設 1）；低於門檻的像素不計入。0 會把整張圖算進去，1 只忽略完全透明像素。
- **R188 JOGL 修正**：預覽改用輕量 `GLJPanel` 畫布、紋理邊緣夾取，並正確路由輕量預覽的滑鼠事件；修正 JOGL 模式未生效或視窗擷取時卡住的問題。
- **模型分支複製**：在模型編輯器選取零件後按「複製分支」，會連同其下所有子零件及所有動畫狀態中的相關軌道一併複製；可選擇直接插入在原分支之後或複製到最後，並自動重映射零件與動畫索引、父子關係及父屬性關鍵影格，可撤銷。
- **GPU 預覽與大型動畫**：開啟 JOGL 時，動畫／模型編輯器與 Animation Lab 改用 JOGL 繪製（含洋蔥皮、軸線／邊界與實驗室五種背景）；關閉時維持軟體畫布。大型 workspace 角色圖只解碼一次並放入有界快取，啟動時背景預熱；預覽的 Time cost 除錯顯示改由「動畫製作」設定獨立開關控制。Java 9+ 會自動帶上 JOGL 模組參數重啟。R188 修正 JOGL 模式未生效或視窗擷取時卡住：畫布改用 `GLJPanel`、紋理邊緣改為夾取，並正確路由輕量預覽的滑鼠事件。
- **修復與檢查**：修正黑太陽的多攻擊動畫名稱（諸如 `maanim_attack1..9` ）、檢查動畫相容性，還有語意檢查和資料包健康檢查。
- **更牛逼的匯出**：可輸出 PNG／GIF（單一週期或自訂區間，可調畫布與自動縮放）；特效動畫也能匯出；一鍵一週期可勾選多個攻擊一起匯出（各別 GIF）。

動畫檔維持原本的文字格式。也順手修了一些舊問題：匯出時會保留部件名稱、模型設定固定以 6 欄寫回、復原紀錄不再無限變大，編輯器版面、工具提示和多語翻譯也整理過。

### 安裝

好吧和原版其實沒啥差別畢竟我也只改了動畫
先備份整合包（尤其是 `user/` 和舊 JAR）。把 JAR 放到整合包根目錄、`BCU_lib/` 和 `assets/` 旁邊，直接啟動即可；原本的存檔和 workspace 動畫都能繼續用。若與主 BCU University fork 共用整合包，Yuna 儲存 `user/config.json` 時會保留主 fork 的額外設定。需要 Java 8 以上。

- JAR：`BCU 0-5-8-13 Yuna's Animation Workshop.jar`
- 版本：`1.0.0.0`
- SHA-256：`FEF9283DF7163D3AFDBF24DA1F0136F89E212E345A4568E67BFDE0770C427E0C`
