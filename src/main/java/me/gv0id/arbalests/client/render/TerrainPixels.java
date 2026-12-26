package me.gv0id.arbalests.client.render;

/// Which pixel of its own texture every pixel of the screen shows, for the starfield to follow (see StarfieldPass): the
/// game's own terrain shader is changed as it is loaded (see TerrainShaderMixin) to write the middle of that pixel, in the
/// world, into a second picture beside the colour, only while a starfield is about (see TerrainPixelsMixin). Whatever gets in
/// the way of it (another mod, a resource pack, the graphics driver) is logged once, and the starfield goes by the blocks'
/// grid instead: right for whole blocks with a texture of 16 pixels, off for the rest.
public final class TerrainPixels {
    private TerrainPixels() {
    }

    //? if <26.2 {
    /// The game's shaders for the ground: the terrain, and blocks being moved (the quaking ground is drawn as those).
    private static final java.util.Set<String> SHADERS = java.util.Set.of(
            //? if >=1.21.11 {
            /*"core/terrain", "core/block"
            *///?} else if >=1.21.2 {
            "core/terrain"
            //?} else {
            /*"rendertype_solid", "rendertype_cutout_mipped", "rendertype_cutout"
            *///?}
    );
    /// Mods that draw the terrain by shaders of their own.
    private static final String[] OWN_TERRAIN = {"sodium", "embeddium", "rubidium", "vulkanmod"};

    /// The changed vertex shaders that worked, by name (the fragment shader needs its own along with it).
    private static final java.util.Map<String, String> VERTEX = new java.util.HashMap<>();
    /// The names of those changed altogether.
    private static final java.util.Set<String> CHANGED = new java.util.HashSet<>();
    /// Not to be used any more, this game.
    private static boolean failed;
    private static boolean checked;

    /// The framebuffer the terrain was drawn into, this frame's; whether it has the second picture now, and whether anything
    /// has been drawn into that since the starfield last used it.
    private static int framebuffer;
    private static boolean on;
    private static boolean drawn;

    /// The game's shader changed, if it is one of the terrain's (as it is, if it isn't, or if that wouldn't work).
    public static String change(String name, boolean vertex, String source) {
        String shader = name.substring(name.indexOf(':') + 1);
        if (source == null || failed || !SHADERS.contains(shader) || name.contains(":") && !name.startsWith("minecraft:")) return source;
        try {
            String changed = vertex ? vertex(source) : fragment(source);
            if (!vertex && !VERTEX.containsKey(shader)) throw new IllegalStateException("its vertex shader isn't changed");
            // (tried out first: a terrain shader that doesn't work would stop the game)
            attempt(vertex ? changed : VERTEX.get(shader), vertex ? null : changed);
            if (vertex) VERTEX.put(shader, changed);
            else CHANGED.add(shader);
            return changed;
        } catch (RuntimeException | LinkageError e) {
            fail("Can't change the game's terrain shader (" + name + (vertex ? ", vertex" : ", fragment") + "), a mod or resource pack may have replaced it", e);
            return source;
        }
    }

    private static String vertex(String source) {
        source = after(source, "out\\s+vec2\\s+texCoord0\\s*;", "\nout vec3 arbalests_at;");
        return after(source, "vec3\\s+pos\\s*=[^;]*;", "\n    arbalests_at = pos;");
    }

    /// Into the second picture: the middle of the pixel of the texture (from the camera) and how big that is (blocks), worked
    /// out from how the place and the texture go on to the pixels of the screen beside this one.
    private static String fragment(String source) {
        if (!java.util.regex.Pattern.compile("uniform\\s+sampler2D\\s+Sampler0\\s*;").matcher(source).find()) throw new IllegalStateException("no texture");
        source = after(source, "#version[^\\n]*", "\n#extension GL_ARB_explicit_attrib_location : enable");
        source = after(source, "in\\s+vec2\\s+texCoord0\\s*;", "\nin vec3 arbalests_at;");
        source = instead(source, "out\\s+vec4\\s+fragColor\\s*;", "layout(location = 0) out vec4 fragColor;\nlayout(location = 1) out vec4 arbalests_pixel;");
        return after(source, "void\\s+main\\s*\\(\\s*\\)\\s*\\{", """

                    vec2 arbalests_texel = texCoord0 * vec2(textureSize(Sampler0, 0));
                    vec2 arbalests_x = dFdx(arbalests_texel), arbalests_y = dFdy(arbalests_texel);
                    vec3 arbalests_right = dFdx(arbalests_at), arbalests_up = dFdy(arbalests_at);
                    float arbalests_turn = arbalests_x.x * arbalests_y.y - arbalests_y.x * arbalests_x.y;
                    arbalests_pixel = vec4(0.0);
                    if (abs(arbalests_turn) > 1.0e-12) {
                        vec3 arbalests_u = (arbalests_right * arbalests_y.y - arbalests_up * arbalests_x.y) / arbalests_turn;
                        vec3 arbalests_v = (arbalests_up * arbalests_x.x - arbalests_right * arbalests_y.x) / arbalests_turn;
                        vec2 arbalests_off = floor(arbalests_texel) + 0.5 - arbalests_texel;
                        arbalests_pixel = vec4(arbalests_at + arbalests_u * arbalests_off.x + arbalests_v * arbalests_off.y, max(length(arbalests_u), length(arbalests_v)));
                    }""");
    }

    private static String after(String source, String what, String more) {
        java.util.regex.Matcher at = java.util.regex.Pattern.compile(what).matcher(source);
        if (!at.find()) throw new IllegalStateException("nothing like " + what + " in it");
        return source.substring(0, at.end()) + more + source.substring(at.end());
    }

    private static String instead(String source, String what, String with) {
        java.util.regex.Matcher at = java.util.regex.Pattern.compile(what).matcher(source);
        if (!at.find()) throw new IllegalStateException("nothing like " + what + " in it");
        return source.substring(0, at.start()) + with + source.substring(at.end());
    }

    /// Compiles them, and links them if there are two, and throws them away.
    private static void attempt(String vertex, String fragment) {
        int one = 0, two = 0, both = 0;
        try {
            one = compiled(org.lwjgl.opengl.GL20.GL_VERTEX_SHADER, vertex);
            if (fragment == null) return;
            two = compiled(org.lwjgl.opengl.GL20.GL_FRAGMENT_SHADER, fragment);
            both = org.lwjgl.opengl.GL20.glCreateProgram();
            org.lwjgl.opengl.GL20.glAttachShader(both, one);
            org.lwjgl.opengl.GL20.glAttachShader(both, two);
            org.lwjgl.opengl.GL20.glLinkProgram(both);
            if (org.lwjgl.opengl.GL20.glGetProgrami(both, org.lwjgl.opengl.GL20.GL_LINK_STATUS) == 0) throw new IllegalStateException(org.lwjgl.opengl.GL20.glGetProgramInfoLog(both));
        } finally {
            if (both != 0) org.lwjgl.opengl.GL20.glDeleteProgram(both);
            if (one != 0) org.lwjgl.opengl.GL20.glDeleteShader(one);
            if (two != 0) org.lwjgl.opengl.GL20.glDeleteShader(two);
        }
    }

    private static int compiled(int type, String source) {
        int shader = org.lwjgl.opengl.GL20.glCreateShader(type);
        org.lwjgl.opengl.GL20.glShaderSource(shader, source);
        org.lwjgl.opengl.GL20.glCompileShader(shader);
        if (org.lwjgl.opengl.GL20.glGetShaderi(shader, org.lwjgl.opengl.GL20.GL_COMPILE_STATUS) != 0) return shader;
        String log = org.lwjgl.opengl.GL20.glGetShaderInfoLog(shader);
        org.lwjgl.opengl.GL20.glDeleteShader(shader);
        throw new IllegalStateException(log);
    }

    private static void fail(String what, Throwable why) {
        if (!failed) me.gv0id.arbalests.Arbalests.LOGGER.error("{}. The Cosmic Disc's starfield goes by the blocks' grid instead: it won't line up with textures that aren't 16x16, nor with blocks off the grid", what, why);
        failed = true;
    }

    private static boolean modLoaded(String id) {
        //? if fabric {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id);
        //?} else {
        /*return net.neoforged.fml.ModList.get().isLoaded(id);
        *///?}
    }

    /// Before a part of the terrain is drawn, into the framebuffer that is bound now (first: the first part of it this frame).
    public static void begin(boolean first) {
        if (first) drawn = false;
        if (failed || !first && !drawn || !StarfieldPass.wanted()) return;
        try {
            if (!checked) {
                checked = true;
                for (String mod : OWN_TERRAIN) if (modLoaded(mod)) throw new IllegalStateException(mod + " draws the terrain by shaders of its own");
                if (!CHANGED.containsAll(SHADERS_NEEDED)) throw new IllegalStateException("the game's terrain shader wasn't changed as it was loaded");
                // (whatever went wrong before isn't ours)
                for (int k = 0; k < 64 && org.lwjgl.opengl.GL11.glGetError() != 0; k++) ;
                attach(org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER_BINDING), true);
                int error = org.lwjgl.opengl.GL11.glGetError();
                if (error != 0) throw new IllegalStateException("OpenGL error " + error);
            } else {
                attach(org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER_BINDING), first);
            }
            drawn = true;
        } catch (RuntimeException | LinkageError e) {
            detach();
            drawn = false;
            fail("Can't draw the terrain's own pixels", e);
        }
    }

    /// The first terrain layers there have to be (moving blocks' shader may be loaded later on).
    private static final java.util.Set<String> SHADERS_NEEDED = java.util.Set.of(
            //? if >=1.21.2 {
            "core/terrain"
            //?} else {
            /*"rendertype_solid", "rendertype_cutout_mipped", "rendertype_cutout"
            *///?}
    );

    /// And after it.
    public static void end() {
        if (on) detach();
    }

    /// Round the quaking ground, drawn after the terrain into the same framebuffer.
    static void again() {
        if (failed || !drawn || on || !CHANGED.containsAll(SHADERS)) return;
        try {
            attach(framebuffer, false);
        } catch (RuntimeException | LinkageError e) {
            detach();
            drawn = false;
            fail("Can't draw the quaking ground's own pixels", e);
        }
    }

    private static void attach(int into, boolean clear) {
        if (into == 0) throw new IllegalStateException("the terrain isn't drawn into a framebuffer");
        com.mojang.blaze3d.pipeline.RenderTarget main = net.minecraft.client.Minecraft.getInstance().getMainRenderTarget();
        if (clear) sized(main.width, main.height);
        framebuffer = into;
        on = true;
        int bound = bind(into);
        org.lwjgl.opengl.GL30.glFramebufferTexture2D(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER, org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT1, org.lwjgl.opengl.GL11.GL_TEXTURE_2D, id(), 0);
        org.lwjgl.opengl.GL20.glDrawBuffers(new int[]{org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0, org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT1});
        org.lwjgl.opengl.GL30.glColorMaski(1, true, true, true, true);
        org.lwjgl.opengl.GL30.glDisablei(org.lwjgl.opengl.GL11.GL_BLEND, 1);
        int status = org.lwjgl.opengl.GL30.glCheckFramebufferStatus(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER);
        if (clear && status == org.lwjgl.opengl.GL30.GL_FRAMEBUFFER_COMPLETE) {
            boolean scissor = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
            if (scissor) org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
            org.lwjgl.opengl.GL30.glClearBufferfv(org.lwjgl.opengl.GL11.GL_COLOR, 1, new float[4]);
            if (scissor) org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        }
        bind(bound);
        if (status != org.lwjgl.opengl.GL30.GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("incomplete framebuffer (" + status + ")");
    }

    /// The framebuffer as the game left it.
    private static void detach() {
        if (!on) return;
        on = false;
        int bound = bind(framebuffer);
        org.lwjgl.opengl.GL20.glDrawBuffers(new int[]{org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0});
        org.lwjgl.opengl.GL30.glFramebufferTexture2D(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER, org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT1, org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, 0);
        bind(bound);
    }

    /// Binds that one, past the game (which goes on thinking it has the one it had: it has, once this is put back). The one before.
    private static int bind(int framebuffer) {
        int bound = org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        if (bound != framebuffer) org.lwjgl.opengl.GL30.glBindFramebuffer(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER, framebuffer);
        return bound;
    }

    /// Room for four whole numbers a pixel, not the game's bytes.
    private static void store(int texture, int width, int height) {
        int bound = org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D);
        org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, texture);
        org.lwjgl.opengl.GL11.glTexParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL12.GL_TEXTURE_MAX_LEVEL, 0);
        org.lwjgl.opengl.GL11.glTexParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER, org.lwjgl.opengl.GL11.GL_NEAREST);
        org.lwjgl.opengl.GL11.glTexParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER, org.lwjgl.opengl.GL11.GL_NEAREST);
        org.lwjgl.opengl.GL11.glTexImage2D(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL30.GL_RGBA32F, width, height, 0, org.lwjgl.opengl.GL11.GL_RGBA, org.lwjgl.opengl.GL11.GL_FLOAT, (java.nio.ByteBuffer) null);
        org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, bound);
    }

    private static int width, height;

    //? if >=1.21.5 {
    /*private static com.mojang.blaze3d.textures.GpuTexture texture;

    private static int id() {
        return ((com.mojang.blaze3d.opengl.GlTexture) texture).glId();
    }
    *///?} else {
    private static int texture;

    private static int id() {
        return texture;
    }

    /// The picture, if the terrain has been drawn into it this frame (else other: of another size, the shader leaves it be).
    static void sample(int sampler, net.minecraft.resources.ResourceLocation other) {
        if (drawn) com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(sampler, texture);
        else com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(sampler, other);
    }
    //?}

    //? if >=1.21.6 {
    /*private static com.mojang.blaze3d.textures.GpuTextureView view;

    /// The picture, if the terrain has been drawn into it this frame (else other: of another size, the shader leaves it be).
    static com.mojang.blaze3d.textures.GpuTextureView sampled(com.mojang.blaze3d.textures.GpuTextureView other) {
        return drawn ? view : other;
    }
    *///?} else if >=1.21.5 {
    /*/// The picture, if the terrain has been drawn into it this frame (else other: of another size, the shader leaves it be).
    static com.mojang.blaze3d.textures.GpuTexture sampled(com.mojang.blaze3d.textures.GpuTexture other) {
        return drawn ? texture : other;
    }
    *///?}

    private static void sized(int width, int height) {
        if (TerrainPixels.width == width && TerrainPixels.height == height) return;
        //? if >=1.21.6 {
        /*if (view != null) view.close();
        if (texture != null) texture.close();
        texture = com.mojang.blaze3d.systems.RenderSystem.getDevice().createTexture("arbalests terrain pixels",
                com.mojang.blaze3d.textures.GpuTexture.USAGE_TEXTURE_BINDING | com.mojang.blaze3d.textures.GpuTexture.USAGE_RENDER_ATTACHMENT, com.mojang.blaze3d.textures.TextureFormat.RGBA8, width, height, 1, 1);
        view = com.mojang.blaze3d.systems.RenderSystem.getDevice().createTextureView(texture);
        *///?} else if >=1.21.5 {
        /*if (texture != null) texture.close();
        texture = com.mojang.blaze3d.systems.RenderSystem.getDevice().createTexture("arbalests terrain pixels", com.mojang.blaze3d.textures.TextureFormat.RGBA8, width, height, 1);
        *///?} else {
        if (texture == 0) texture = org.lwjgl.opengl.GL11.glGenTextures();
        //?}
        store(id(), width, height);
        TerrainPixels.width = width;
        TerrainPixels.height = height;
    }
    //?}
}
