/*
 * Decompiled with CFR 0.152.
 */
package page;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ToolTipManager;
import main.MainBCU;
import page.CustomComp;
import page.LocComp;
import page.MainFrame;
import page.MainLocale;
import page.MenuBarHandler;
import page.RetFunc;
import utilpc.BGImage;
import utilpc.PP;

public abstract class Page
extends JPanel
implements RetFunc {
    private static final long serialVersionUID = 1L;
    public static Color BGCOLOR = MainBCU.light || !MainBCU.nimbus ? new Color(255, 255, 255) : new Color(54, 54, 54);
    protected final Page front;
    private final List<Page> subPages = new ArrayList<Page>();
    private final Set<Field> accumulatedTables = new HashSet<Field>();
    private boolean resizing = false;
    public boolean needResize = true;
    private int adjusting;
    private PP previousDimension = this.getXY();

    static {
        ToolTipManager.sharedInstance().setInitialDelay(100);
    }

    public static String get(int i, String s) {
        return MainLocale.getLoc(i, s);
    }

    public static String[] get(int i, String s, int m) {
        return MainLocale.getLoc(i, s, m);
    }

    /**
     * Yuna R188 JOGL fix: true when a global AWT mouse event belongs
     * to a preview canvas. MainFrame forwards toolkit events to the active page; with a lightweight
     * JOGL canvas (GLJPanel) the event source is the enclosing heavyweight window/page and the
     * coordinates are window-relative. Resolve the deepest component under the pointer instead of
     * comparing only e.getSource(), while leaving buttons, tables and other controls to their own
     * mouse handling.
     */
    protected static boolean isPreviewMouse(MouseEvent e, Object preview) {
        if (e == null || preview == null)
            return false;
        if (e.getSource() == preview)
            return true;
        Object src = e.getSource();
        if (src instanceof Component && preview instanceof Component) {
            try {
                Component deep = javax.swing.SwingUtilities.getDeepestComponentAt((Component)src, e.getX(),
                        e.getY());
                if (deep == preview)
                    return true;
                if (deep != null
                        && javax.swing.SwingUtilities.isDescendingFrom(deep, (Component)preview))
                    return true;
            } catch (Throwable th) {
            }
        }
        return false;
    }

    /** Yuna R188 JOGL fix: translate a global mouse event into preview-canvas coordinates. */
    protected static Point previewPoint(MouseEvent e, Component preview) {
        if (e == null)
            return new Point();
        Object src = e.getSource();
        if (preview != null && src != preview && src instanceof Component) {
            try {
                return javax.swing.SwingUtilities.convertPoint((Component)src, e.getPoint(), preview);
            } catch (Throwable th) {
            }
        }
        return e.getPoint();
    }

    /**
     * Yuna R188 JOGL fix: retarget a global mouse event to a preview canvas with converted
     * coordinates so preview handlers that compute deltas from e.getX()/e.getY() do not mix
     * coordinate origins when the canvas is a lightweight GLJPanel.
     */
    protected static MouseEvent previewEvent(MouseEvent e, Component preview) {
        if (e == null || preview == null || e.getSource() == preview)
            return e;
        Point p = previewPoint(e, preview);
        try {
            return new MouseEvent(preview, e.getID(), e.getWhen(), e.getModifiers(), p.x, p.y,
                    e.getClickCount(), e.isPopupTrigger(), e.getButton());
        } catch (Throwable th) {
            return e;
        }
    }

    public static void renewLoc(Page p) {
        MainLocale.redefine();
        while (p != null) {
            Component[] componentArray = p.getComponents();
            int n = componentArray.length;
            int n2 = 0;
            while (n2 < n) {
                Component c = componentArray[n2];
                if (c instanceof LocComp) {
                    ((LocComp)((Object)c)).reLoc();
                }
                ++n2;
            }
            p.renew();
            p = p.front;
        }
    }

    public static void set(Component jc, int winx, int winy, int x, int y, int w, int h) {
        jc.setBounds(x * winx / 2300, y * winy / 1300, w * winx / 2300, h * winy / 1300);
    }

    protected static int size(int x, int y, int a) {
        return Math.min(a * x / 2300, a * y / 1300);
    }

    protected static PP size(int x, int y, int a, int v) {
        return new PP((float)(a * x) / 2300.0f, (float)(v * y) / 1300.0f);
    }

    protected Page(Page p) {
        this.front = p;
        this.setBackground(BGCOLOR);
        this.setLayout(null);
        this.accumulateJTable(this.getClass());
    }

    private void accumulateJTable(Class<?> cls) {
        Field[] fields = cls.getDeclaredFields();
        int i = 0;
        while (i < cls.getDeclaredFields().length) {
            if (JTable.class.isAssignableFrom(fields[i].getType())) {
                this.accumulatedTables.add(fields[i]);
            }
            ++i;
        }
        if (cls.getSuperclass() != null && Page.class.isAssignableFrom(cls.getSuperclass())) {
            this.accumulateJTable(cls.getSuperclass());
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        BGImage.paint(g, this);
    }

    @Override
    public Component add(Component c) {
        if (c instanceof CustomComp) {
            CustomComp cc = (CustomComp)((Object)c);
            cc.added(this);
        }
        this.needResize = true;
        return super.add(c);
    }

    @Override
    public void callBack(Object newParam) {
    }

    public void assignSubPage(Page ... pages) {
        if (pages == null) {
            return;
        }
        int i = 0;
        while (i < pages.length) {
            Page page = pages[i];
            if (page != null && !this.subPages.contains(page)) {
                this.subPages.add(page);
            }
            ++i;
        }
    }

    public void detachSubPage(Page ... pages) {
        if (pages == null) {
            return;
        }
        int i = 0;
        while (i < pages.length) {
            Page page = pages[i];
            if (page != null) {
                this.subPages.remove(page);
            }
            ++i;
        }
    }

    public final synchronized void componentResized(int x, int y) {
        Component[] cs;
        if (this.resizing) {
            return;
        }
        this.resizing = true;
        int barHeight = MenuBarHandler.getBar().getHeight();
        this.resized(x, y - barHeight);
        if (this.front != null) {
            this.front.componentResized(x, y);
        }
        Component[] componentArray = cs = this.getComponents();
        int n = cs.length;
        int n2 = 0;
        while (n2 < n) {
            Component c = componentArray[n2];
            if (c instanceof Page) {
                ((Page)c).componentResized(x, y);
            }
            this.fontSetter(c);
            ++n2;
        }
        this.repaint();
        this.resizing = false;
    }

    public final Page getFront() {
        if (this.front != null) {
            this.front.setBackground(BGCOLOR);
        }
        return this.front;
    }

    public final PP getXY() {
        JRootPane jrp = MainFrame.F.getRootPane();
        return new PP(jrp.getWidth(), jrp.getHeight());
    }

    public boolean isAdj() {
        return this.adjusting > 0;
    }

    public void fireDimensionChanged() {
        this.needResize = true;
    }

    @Override
    public void remove(Component comp) {
        super.remove(comp);
        this.needResize = true;
    }

    private void resized() {
        PP dimension = this.getXY();
        if (this.needResize || !dimension.equals(this.previousDimension)) {
            this.needResize = false;
            Point p = dimension.toPoint();
            this.componentResized(p.x, p.y);
            this.previousDimension = dimension;
        }
        int i = 0;
        while (i < this.subPages.size()) {
            this.subPages.get(i).resized();
            ++i;
        }
    }

    protected void change(boolean b) {
        this.adjusting += b ? 1 : -1;
    }

    protected <T> void change(T t, Consumer<T> c) {
        ++this.adjusting;
        c.accept(t);
        --this.adjusting;
    }

    protected synchronized void changePanel(Page p) {
        MainFrame.changePanel(p);
    }

    protected void exit() {
    }

    protected final void exitAll() {
        this.exit();
        if (this.front != null) {
            this.front.exitAll();
        }
    }

    protected final Page getRootPage() {
        return this.front == null ? this : this.front.getRootPage();
    }

    protected final Page getThis() {
        return this;
    }

    protected void keyPressed(KeyEvent e) {
    }

    protected void keyReleased(KeyEvent e) {
    }

    protected void keyTyped(KeyEvent e) {
    }

    protected void leave() {
    }

    protected void mouseClicked(MouseEvent e) {
    }

    protected void mouseDragged(MouseEvent e) {
    }

    protected void mouseMoved(MouseEvent e) {
    }

    protected void mousePressed(MouseEvent e) {
    }

    protected void mouseReleased(MouseEvent e) {
    }

    protected void mouseWheel(MouseEvent e) {
    }

    protected void renew() {
    }

    protected abstract void resized(int var1, int var2);

    protected abstract JButton getBackButton();

    public final synchronized void timer(int t) {
        this.resized();
        this.updateTableFromPage(this);
        int i = 0;
        while (i < this.subPages.size()) {
            this.updateTableFromPage(this.subPages.get(i));
            ++i;
        }
        this.onTimer(t);
    }

    private synchronized void updateTableFromPage(Page p) {
        try {
            for (Field field : this.accumulatedTables) {
                if (!field.isAccessible()) {
                    field.setAccessible(true);
                }
                JTable result = (JTable)field.get(p);
                result.revalidate();
                result.repaint();
                result.getTableHeader().revalidate();
                result.getTableHeader().repaint();
            }
        }
        catch (Exception exception) {}
    }

    public synchronized void onTimer(int t) {
    }

    protected void themeChanged() {
    }

    protected void windowActivated() {
    }

    protected void windowDeactivated() {
    }

    private void fontSetter(Component c) {
        if (c == null) {
            return;
        }
        c.setFont(MainFrame.font);
        if (c instanceof JScrollPane) {
            JScrollPane jsp = (JScrollPane)c;
            this.fontSetter(jsp.getViewport().getView());
        } else if (c instanceof JTable) {
            JTable t = (JTable)c;
            this.fontSetter(t.getTableHeader());
        } else if (c instanceof Container) {
            Container con = (Container)c;
            Component[] componentArray = con.getComponents();
            int n = componentArray.length;
            int n2 = 0;
            while (n2 < n) {
                Component ic = componentArray[n2];
                this.fontSetter(ic);
                ++n2;
            }
        }
    }
}
