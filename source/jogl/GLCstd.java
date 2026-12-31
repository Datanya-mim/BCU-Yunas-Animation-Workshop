/*
 * JOGL canvas base.
 *
 * 3.1.0: GLCstd now extends GLJPanel instead of GLCanvas. GLCanvas is a heavyweight AWT
 * component that presents through a native WGL swap chain; on Windows 11 24H2+ Discord's
 * window stream (Windows Graphics Capture) can stall that OpenGL swap and freeze the whole
 * event dispatch thread. GLJPanel renders OpenGL into an offscreen buffer and presents it as a
 * normal lightweight Swing component, so Discord/OBS window capture sees ordinary composited
 * pixels and cannot block the GL swap chain.
 *
 * The rest of the BCU JOGL integration (GLBattleBox / GLViewBox / GLGraphics / ResManager) only
 * relies on the GLAutoDrawable API; pages were adjusted to treat the canvas as a Component.
 */
package jogl;

import com.jogamp.opengl.GLAutoDrawable;
import com.jogamp.opengl.GLCapabilitiesImmutable;
import com.jogamp.opengl.GLEventListener;
import com.jogamp.opengl.awt.GLJPanel;
import java.awt.AWTException;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import jogl.GLStatic;
import jogl.util.ResManager;

public abstract class GLCstd
extends GLJPanel
implements GLEventListener {
    private static final long serialVersionUID = 1L;
    /** proves the GLJPanel base is active */
    public static final String PANEL_MARK = "GLJPanel";

    protected GLCstd() {
        super((GLCapabilitiesImmutable)GLStatic.GLC);
        this.setOpaque(true);
        this.addGLEventListener(this);
    }

    @Override
    public void dispose(GLAutoDrawable drawable) {
        ResManager.get(drawable.getGL().getGL2()).dispose();
    }

    /**
     * Screen capture for the recording / export paths. The GLJPanel is a normal Swing component, so
     * Robot captures the composited pixels (including the GLJPanel blit) just like the old GLCanvas.
     */
    public BufferedImage getScreen() {
        try {
            Rectangle r = this.getBounds();
            Point p = this.getLocationOnScreen();
            r.x = p.x;
            r.y = p.y;
            return new Robot().createScreenCapture(r);
        } catch (AWTException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public void init(GLAutoDrawable drawable) {
    }

    @Override
    public void reshape(GLAutoDrawable drawable, int x, int y, int width, int height) {
    }
}
