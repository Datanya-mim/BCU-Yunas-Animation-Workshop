/*
 * Override of jogl.util.ResManager.
 *
 * The decompiled JOGL resource manager uploaded every texture with
 *     glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S/T, GL_REPEAT)
 * Sprites are drawn from a shared texture atlas and scaled with GL_LINEAR. With REPEAT a sprite whose texture
 * coordinates touch or slightly cross its atlas rect can sample neighbouring atlas pixels (or wrap to the
 * opposite edge), causing visible stripes or colour bleed on JOGL. Clamping to the edge keeps every sample
 * inside the sprite. The filtering itself is left untouched to keep the original look.
 */
package jogl.util;

import com.jogamp.opengl.GL2;
import com.jogamp.opengl.GL2ES2;
import com.jogamp.opengl.GLException;
import com.jogamp.opengl.util.glsl.ShaderCode;
import com.jogamp.opengl.util.glsl.ShaderProgram;
import com.jogamp.opengl.util.texture.TextureData;
import java.io.IOException;
import java.io.InputStream;
import java.nio.Buffer;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jogl.GLStatic;
import jogl.util.GLGraphics;
import jogl.util.GLImage;
import main.MainBCU;
import org.apache.commons.io.IOUtils;

public class ResManager {
    /** proves this override is the class on the classpath */
    public static final String FORK_TEXTURE_WRAP = "CLAMP_TO_EDGE";
    public static final Map<GL2, ResManager> MAP = new HashMap<GL2, ResManager>();
    protected int mode;
    protected int para;
    protected int prog;
    protected int solid;
    private final GL2 gl;
    private final Map<GLImage, Integer> mem = new HashMap<GLImage, Integer>();

    public static ResManager get(GL2 gl) {
        if (MAP.containsKey(gl)) {
            return MAP.get(gl);
        }
        ResManager tm = new ResManager(gl);
        MAP.put(gl, tm);
        return tm;
    }

    private static String load(String name) throws IOException {
        String path = String.valueOf(MainBCU.WRITE ? "src/" : "") + "jogl/util/shader/" + name;
        InputStream stream = ClassLoader.getSystemResourceAsStream(path);
        if (stream == null) {
            throw new IOException("Failed to get resource : " + path);
        }
        List<String> ls = IOUtils.readLines((InputStream)stream, (Charset)Charset.defaultCharset());
        StringBuilder source = new StringBuilder();
        for (String str : ls) {
            source.append(str);
        }
        return source.toString();
    }

    private ResManager(GL2 gl2) {
        this.gl = gl2;
        this.setupShader(this.gl);
    }

    public void dispose() {
        int n = this.mem.size();
        int[] tex = new int[n];
        int i = 0;
        for (int x : this.mem.values()) {
            tex[i++] = x;
        }
        if (n > 0) {
            this.gl.glDeleteTextures(n, tex, 0);
        }
        this.gl.glDeleteProgram(this.prog);
    }

    public int load(GLGraphics g, GLImage img) {
        if (this.mem.containsKey(img = img.root())) {
            return this.mem.get(img);
        }
        int[] arr = new int[1];
        this.gl.glGenTextures(1, arr, 0);
        int id = arr[0];
        this.mem.put(img, id);
        g.bind(id);
        TextureData data = img.data;
        int w = data.getWidth();
        int h = data.getHeight();
        int pf = data.getPixelFormat();
        int pt = data.getPixelType();
        Buffer bf = data.getBuffer();
        this.gl.glTexImage2D(3553, 0, data.getInternalFormat(), w, h, data.getBorder(), pf, pt, bf);
        /*
         * GL_TEXTURE_WRAP_S/T = GL_CLAMP_TO_EDGE (33071). The original code used GL_REPEAT (10497), which is the
         * texture atlas bleed described in the file header: it was the source of the screen tall gold stripes on
         * the JOGL renderer. S/T stay clamped, filtering stays GL_LINEAR (9729) so the look is unchanged.
         */
        this.gl.glTexParameteri(3553, 10242, 33071);
        this.gl.glTexParameteri(3553, 10243, 33071);
        this.gl.glTexParameteri(3553, 10240, 9729);
        this.gl.glTexParameteri(3553, 10241, 9729);
        return arr[0];
    }

    private void readShader$0() throws IOException {
        int[] suc = new int[1];
        int vi = this.gl.glCreateShader(35633);
        String vc = ResManager.load("120.vp");
        this.gl.glShaderSource(vi, 1, new String[]{vc}, new int[]{vc.length()}, 0);
        this.gl.glCompileShader(vi);
        this.gl.glGetShaderiv(vi, 35713, suc, 0);
        if (suc[0] == 0) {
            int[] a = new int[1];
            byte[] b = new byte[512];
            this.gl.glGetShaderInfoLog(vi, 512, a, 0, b, 0);
            System.out.println("VS: " + new String(Arrays.copyOf(b, a[0])));
        }
        int fi = this.gl.glCreateShader(35632);
        String fc = ResManager.load("120.fp");
        this.gl.glShaderSource(fi, 1, new String[]{fc}, new int[]{fc.length()}, 0);
        this.gl.glCompileShader(fi);
        this.gl.glGetShaderiv(fi, 35713, suc, 0);
        if (suc[0] == 0) {
            int[] a = new int[1];
            byte[] b = new byte[512];
            this.gl.glGetShaderInfoLog(fi, 512, a, 0, b, 0);
            System.out.println("FS: " + new String(Arrays.copyOf(b, a[0])));
        }
        this.prog = this.gl.glCreateProgram();
        this.gl.glAttachShader(this.prog, vi);
        this.gl.glAttachShader(this.prog, fi);
        this.gl.glDeleteShader(vi);
        this.gl.glDeleteShader(fi);
        this.gl.glLinkProgram(this.prog);
        this.mode = this.gl.glGetUniformLocation(this.prog, "mode");
        this.para = this.gl.glGetUniformLocation(this.prog, "para");
        this.solid = this.gl.glGetUniformLocation(this.prog, "solid");
    }

    private void readShader$1() {
        ShaderCode vp0 = ShaderCode.create((GL2ES2)this.gl, (int)35633, this.getClass(), (String)"shader", (String)"shader/bin", (String)"130", (boolean)true);
        ShaderCode fp0 = ShaderCode.create((GL2ES2)this.gl, (int)35632, this.getClass(), (String)"shader", (String)"shader/bin", (String)"130", (boolean)true);
        vp0.defaultShaderCustomization((GL2ES2)this.gl, true, true);
        fp0.defaultShaderCustomization((GL2ES2)this.gl, true, true);
        ShaderProgram sp0 = new ShaderProgram();
        sp0.add((GL2ES2)this.gl, vp0, System.err);
        sp0.add((GL2ES2)this.gl, fp0, System.err);
        sp0.link((GL2ES2)this.gl, System.err);
        sp0.validateProgram((GL2ES2)this.gl, System.err);
        this.prog = sp0.program();
        this.mode = this.gl.glGetUniformLocation(this.prog, "mode");
        this.para = this.gl.glGetUniformLocation(this.prog, "para");
        this.solid = this.gl.glGetUniformLocation(this.prog, "solid");
    }

    private void setupShader(GL2 gl) {
        try {
            if (GLStatic.JOGL_SHADER) {
                try {
                    this.readShader$1();
                }
                catch (GLException gLException) {
                    this.readShader$0();
                }
            } else {
                this.readShader$0();
            }
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }
}

