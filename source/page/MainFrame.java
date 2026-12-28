
package page;

import common.system.P;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsDevice;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.MenuElement;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import main.MainBCU;
import main.Opts;
import main.Printer;
import page.LoadPage;
import page.MenuBarHandler;
import page.Page;
import page.SavePage;
import utilpc.BGImage;
import utilpc.PP;
import utilpc.Theme;

public class MainFrame
extends JFrame {
    private static final long serialVersionUID = 1L;
    public static int x = 0;
    public static int y = 0;
    public static Rectangle rect = null;
    public static Rectangle crect = null;
    public static Font font = null;
    public static boolean closeClicked = false;
    public static String fontType = "Dialog";
    public static int fontStyle = 0;
    public static final int fontSize = 24;
    public static MainFrame F;
    private static Page mainPanel;
    private boolean settingsize = false;
    private boolean changingPanel = false;
    private Rectangle windowedBounds = null;

    static {
        mainPanel = null;
    }

    public static void changePanel(Page p) {
        F.FchangePanel(p);
        JMenuItem back = MenuBarHandler.getFileItem("Go Back");
        if (back != null && p != null) {
            back.setEnabled(p.getBackButton() != null);
        }
    }

    public static void setLightTheme(boolean light) {
        if (!MainBCU.nimbus) {
            return;
        }
        MainBCU.light = light;
        if (light) {
            Theme.LIGHT.setTheme();
            Page.BGCOLOR = new Color(255, 255, 255);
        } else {
            Theme.DARK.setTheme();
            Page.BGCOLOR = new Color(40, 40, 40);
        }
        if (F != null) {
            if (mainPanel != null) {
                mainPanel.setBackground(Page.BGCOLOR);
            }
            HashMap<Component, Font> menuFonts = new HashMap<Component, Font>();
            if (F.getJMenuBar() != null) {
                MainFrame.collectMenuFonts(F.getJMenuBar(), menuFonts);
            }
            SwingUtilities.updateComponentTreeUI(F);
            for (Map.Entry e : menuFonts.entrySet()) {
                ((Component)e.getKey()).setFont((Font)e.getValue());
            }
            if (mainPanel != null) {
                mainPanel.themeChanged();
            }
        }
    }

    private static void collectMenuFonts(MenuElement element, Map<Component, Font> fonts) {
        Component c = element.getComponent();
        if (c != null) {
            fonts.put(c, c.getFont());
        }
        MenuElement[] menuElementArray = element.getSubElements();
        int n = menuElementArray.length;
        int n2 = 0;
        while (n2 < n) {
            MenuElement sub = menuElementArray[n2];
            MainFrame.collectMenuFonts(sub, fonts);
            ++n2;
        }
    }

    public static void setCustomBG(boolean enabled) {
        MainBCU.customBG = enabled;
        BGImage.reset();
        if (F != null) {
            F.repaint();
        }
    }

    public static void setBorderless(boolean borderless) {
        MainBCU.borderless = borderless;
        if (F != null) {
            F.FsetBorderless(borderless);
        }
    }

    public static void exitAll() {
        if (mainPanel != null) {
            mainPanel.exitAll();
        }
    }

    public static Page getPanel() {
        return mainPanel;
    }

    public static void timer(int t) {
        if (mainPanel != null && !MainFrame.F.changingPanel) {
            mainPanel.timer(t);
        }
    }

    protected static void resized() {
        F.Fresized();
    }

    private static void setFonts(int f) {
        ArrayList ks = new ArrayList();
        ArrayList<FontUIResource> fr = new ArrayList<FontUIResource>();
        font = new Font(fontType, fontStyle, f);
        FontUIResource fontRes = new FontUIResource(font);
        Enumeration keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (!(value instanceof FontUIResource)) continue;
            ks.add(key);
            fr.add(fontRes);
        }
        int i = 0;
        while (i < ks.size()) {
            UIManager.put(ks.get(i), fr.get(i));
            ++i;
        }
    }

    public static final String WORKSHOP_VERSION = "1.0.0.0";

    public MainFrame(String ver) {
        /* The program window title stays in English regardless of the interface language. */
        super("Battle Cats Ultimate Ver " + ver + " Yuna's Animation Workshop " + WORKSHOP_VERSION);
        installAppIcon(this);
        this.setLayout(null);
        this.addListener();
        this.sizer();
    }

    private static void installAppIcon(JFrame frame) {
        if (frame == null)
            return;
        try {
            ArrayList<Image> icons = new ArrayList<Image>();
            int[] sizes = {16, 24, 32, 48, 64, 128, 256};
            for (int s : sizes) {
                BufferedImage im = readIcon("/org/page/appicon_" + s + ".png");
                if (im != null)
                    icons.add(im);
            }
            if (icons.isEmpty()) {
                BufferedImage im = readIcon("/org/page/appicon.png");
                if (im != null)
                    icons.add(im);
            }
            if (!icons.isEmpty())
                frame.setIconImages(icons);
        } catch (Throwable th) {
        }
    }

    private static BufferedImage readIcon(String path) {
        InputStream in = null;
        try {
            in = MainFrame.class.getResourceAsStream(path);
            return in == null ? null : ImageIO.read(in);
        } catch (Throwable th) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable th) {
                }
            }
        }
    }

    public void initialize() {
        F = this;
        MainFrame.changePanel(new LoadPage());
        this.Fresized();
        this.addCredit();
    }

    private javax.swing.JLabel credit;
    private boolean creditAllowed;
    private static final Color CREDIT_DEFAULT_FG = new Color(150, 190, 205);

    private void addCredit() {
        if (this.credit != null)
            return;
        CreditLabel c = new CreditLabel(MainFrame.creditText());
        c.setFont(new Font(MainFrame.fontType, Font.BOLD, 14));
        c.setForeground(CREDIT_DEFAULT_FG);
        c.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 12, 3, 12));
        this.credit = c;
        this.getLayeredPane().add(c, Integer.valueOf(javax.swing.JLayeredPane.POPUP_LAYER));
        this.positionCredit();
        this.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                MainFrame.this.positionCredit();
            }

            @Override
            public void componentMoved(ComponentEvent e) {
                MainFrame.this.positionCredit();
            }
        });
    }

    private static String creditText() {
        String code = "en";
        try {
            code = common.CommonStatic.getConfig().lang.code;
        } catch (Throwable t) {
        }
        if ("zh".equals(code)) return "\u672cBCU fork \u7531Datanya\u5236\u4f5c";
        if ("jp".equals(code)) return "\u3053\u306eBCU fork\u306fDatanya\u5236\u4f5c";
        if ("kr".equals(code)) return "\uc774 BCU fork\ub294 Datanya \uc81c\uc791";
        if ("ru".equals(code)) return "\u042d\u0442\u043e\u0442 BCU fork \u0441\u043e\u0437\u0434\u0430\u043d Datanya";
        if ("es".equals(code)) return "Este BCU fork lo hizo Datanya";
        if ("fr".equals(code)) return "Ce fork BCU est r\u00e9alis\u00e9 par Datanya";
        if ("it".equals(code)) return "Questo BCU fork \u00e8 di Datanya";
        if ("de".equals(code)) return "Dieser BCU-Fork ist von Datanya";
        if ("th".equals(code)) return "BCU fork \u0e19\u0e35\u0e49\u0e2a\u0e23\u0e49\u0e32\u0e07\u0e42\u0e14\u0e22 Datanya";
        return "This BCU fork is made by Datanya";
    }

    public void refreshCredit(Page p) {
        if (this.credit == null)
            return;
        try {
            this.credit.setText(MainFrame.creditText());
        } catch (Throwable t) {
        }
        this.creditAllowed = p instanceof MainPage;
        try {
            this.positionCredit();
        } catch (Throwable t) {
        }
    }

    private void positionCredit() {
        if (this.credit == null)
            return;
        Dimension d = this.credit.getPreferredSize();
        int w = this.getRootPane().getWidth();
        int h = this.getRootPane().getHeight();
        if (w <= 0) w = this.getWidth();
        if (h <= 0) h = this.getHeight();
        this.credit.setBounds((w - d.width) / 2, h - d.height - 16, d.width, d.height);
        boolean show = this.creditAllowed;
        try {
            Page p = MainFrame.getPanel();
            if (show && p instanceof MainPage) {
                java.lang.reflect.Field tf = MainPage.class.getDeclaredField("tips");
                tf.setAccessible(true);
                java.awt.Component tips = (java.awt.Component)tf.get(p);
                if (tips != null && tips.getBounds().intersects(this.credit.getBounds()))
                    show = false;
            }
        } catch (Throwable t) {
        }
        this.credit.setVisible(show);
    }

    private static class CreditLabel extends javax.swing.JLabel {
        private static final long serialVersionUID = 1L;

        CreditLabel(String text) {
            super(text);
            this.setOpaque(false);
            this.setFocusable(false);
        }

        @Override
        public boolean contains(int x, int y) {
            return false;
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D)g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(8, 12, 18, 120));
            g2.fillRoundRect(0, 0, this.getWidth() - 1, this.getHeight() - 1, 16, 16);
            g2.setColor(new Color(13, 220, 254, 55));
            g2.drawRoundRect(0, 0, this.getWidth() - 1, this.getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public Color getForeground() {
            return MainFrame.CREDIT_DEFAULT_FG;
        }
    }

    private static Rectangle screenBounds(Rectangle r) {
        Point c = new Point(r.x + r.width / 2, r.y + r.height / 2);
        GraphicsDevice[] graphicsDeviceArray = GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
        int n = graphicsDeviceArray.length;
        int n2 = 0;
        while (n2 < n) {
            GraphicsDevice d = graphicsDeviceArray[n2];
            Rectangle b = d.getDefaultConfiguration().getBounds();
            if (b.contains(c)) {
                return b;
            }
            ++n2;
        }
        return new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
    }

    private void FsetBorderless(boolean borderless) {
        Rectangle target;
        if (this.isUndecorated() == borderless) {
            return;
        }
        if (borderless) {
            this.windowedBounds = this.getBounds();
            target = MainFrame.screenBounds(this.windowedBounds);
        } else {
            target = this.windowedBounds != null ? this.windowedBounds : crect;
        }
        this.dispose();
        this.setUndecorated(borderless);
        if (target != null) {
            this.setBounds(target);
        }
        this.setVisible(true);
        this.Fresized();
    }

    public void sizer() {
        if (MainBCU.borderless) {
            this.setUndecorated(true);
        }
        if (crect == null) {
            PP screen = new PP(Toolkit.getDefaultToolkit().getScreenSize());
            rect = new PP(0.0f, 0.0f).toRectangle(new P(screen.x, screen.y));
            this.setBounds(rect);
            this.setVisible(true);
            int nx = MainFrame.rect.width - this.getRootPane().getWidth();
            int ny = MainFrame.rect.height - this.getRootPane().getHeight();
            crect = rect;
            if (nx != x || ny != y) {
                x = nx;
                y = ny;
            }
        } else {
            rect = MainBCU.borderless ? MainFrame.screenBounds(crect) : crect;
            this.setBounds(rect);
            this.setVisible(true);
        }
    }

    private void addListener() {
        this.setDefaultCloseOperation(0);
        this.addWindowListener(new WindowAdapter(){

            @Override
            public void windowActivated(WindowEvent arg0) {
                if (mainPanel != null) {
                    mainPanel.windowActivated();
                }
            }

            @Override
            public void windowClosing(WindowEvent arg0) {
                JMenuItem menu = MenuBarHandler.getFileItem("Save All");
                if (menu != null) {
                    menu.setEnabled(false);
                }
                if (!closeClicked) {
                    boolean[] conf = Opts.confirmSave();
                    if (conf != null) {
                        MainFrame.changePanel(new SavePage(conf));
                    } else if (menu != null) {
                        menu.setEnabled(true);
                    }
                } else {
                    Opts.warnPop("Saving progress...\nPlease wait!", "Saving");
                }
            }

            @Override
            public void windowDeactivated(WindowEvent arg0) {
                if (mainPanel != null) {
                    mainPanel.windowDeactivated();
                }
            }
        });
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event.getID() == 401 && mainPanel != null) {
                mainPanel.keyPressed((KeyEvent)event);
            }
            if (event.getID() == 402 && mainPanel != null) {
                mainPanel.keyReleased((KeyEvent)event);
            }
            if (event.getID() == 400 && mainPanel != null) {
                mainPanel.keyTyped((KeyEvent)event);
            }
        }, 8L);
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event.getID() == 501 && mainPanel != null) {
                mainPanel.mousePressed((MouseEvent)event);
            }
            if (event.getID() == 502 && mainPanel != null) {
                mainPanel.mouseReleased((MouseEvent)event);
            }
            if (event.getID() == 500 && mainPanel != null) {
                mainPanel.mouseClicked((MouseEvent)event);
            }
        }, 16L);
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event.getID() == 503 && mainPanel != null) {
                mainPanel.mouseMoved((MouseEvent)event);
            }
            if (event.getID() == 506 && mainPanel != null) {
                mainPanel.mouseDragged((MouseEvent)event);
            }
        }, 32L);
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event.getID() == 507 && mainPanel != null) {
                mainPanel.mouseWheel((MouseEvent)event);
            }
        }, 131072L);
        this.addComponentListener(new ComponentAdapter(){

            @Override
            public void componentMoved(ComponentEvent arg0) {
                MainFrame.this.setCrect();
            }

            @Override
            public void componentResized(ComponentEvent arg0) {
                MainFrame.this.Fresized();
                MainFrame.this.setCrect();
            }
        });
    }

    private void FchangePanel(Page p) {
        if (p == null) {
            return;
        }
        this.changingPanel = true;
        if (mainPanel != null) {
            if (p.getFront() == mainPanel) {
                mainPanel.leave();
            } else {
                mainPanel.exit();
            }
        }
        this.add(p);
        if (mainPanel != null) {
            this.remove(mainPanel);
        }
        mainPanel = p;
        this.validate();
        p.renew();
        this.refreshCredit(p);
        this.repaint();
        this.changingPanel = false;
    }

    private void Fresized() {
        if (this.settingsize) {
            return;
        }
        this.settingsize = true;
        int w = this.getRootPane().getWidth();
        int h = this.getRootPane().getHeight();
        try {
            MainFrame.setFonts(Page.size(w, h, 24));
        }
        catch (ConcurrentModificationException concurrentModificationException) {
            Printer.p("MainFrame", 217, "Failed to set Font");
        }
        if (mainPanel != null) {
            mainPanel.componentResized(w, h);
        }
        this.settingsize = false;
    }

    private void setCrect() {
        if (this.isUndecorated()) {
            return;
        }
        Dimension d = Toolkit.getDefaultToolkit().getScreenSize();
        Rectangle r = this.getBounds();
        if (r.x + r.width >= 0 && r.y >= 0 && r.x < d.width && r.y - r.height < d.height) {
            crect = r;
        }
    }
}
