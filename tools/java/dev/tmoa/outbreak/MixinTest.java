package dev.tmoa.outbreak;

import com.llamalad7.mixinextras.MixinExtrasBootstrap;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.launch.platform.container.ContainerHandleVirtual;
import org.spongepowered.asm.launch.platform.container.IContainerHandle;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.IMixinTransformerFactory;
import org.spongepowered.asm.service.IClassBytecodeProvider;
import org.spongepowered.asm.service.IClassProvider;
import org.spongepowered.asm.service.IClassTracker;
import org.spongepowered.asm.service.IGlobalPropertyService;
import org.spongepowered.asm.service.IMixinAuditTrail;
import org.spongepowered.asm.service.IMixinInternal;
import org.spongepowered.asm.service.IPropertyKey;
import org.spongepowered.asm.service.ITransformerProvider;
import org.spongepowered.asm.service.MixinServiceAbstract;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Applies every mixin of the mod to the classes of the game, as the loader would, and looks whether each of them is called
 * from its place. Runs the real Mixin library without the game. Arguments: names of the mixin classes.
 */
public final class MixinTest {
    static IMixinTransformerFactory factory;

    private MixinTest() {
    }

    public static void main(String[] mixins) throws Exception {
        MixinBootstrap.init();
        // MixinExtras adds itself to a transformer that is already there.
        IMixinTransformer transformer = factory.createTransformer();
        MixinExtrasBootstrap.init();
        Mixins.addConfiguration("tmoa_outbreak.mixins.json");
        Mixins.addConfiguration("tmoa_outbreak.glow.mixins.json");
        var phase = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
        phase.setAccessible(true);
        phase.invoke(null, MixinEnvironment.Phase.INIT);
        phase.invoke(null, MixinEnvironment.Phase.DEFAULT);
        // A client also plays the server, so this side has all of them.
        MixinEnvironment.getCurrentEnvironment().setSide(MixinEnvironment.Side.CLIENT);
        int applied = 0;
        for (String mixin : mixins) {
            ClassNode source = node(mixin);
            for (var mark : source.invisibleAnnotations) {
                if (!mark.desc.endsWith("/Mixin;")) {
                    continue;
                }
                for (Object target : (List<?>) mark.values.get(1)) {
                    applied += apply(transformer, source, ((Type) target).getClassName());
                }
            }
        }
        System.out.println("mixin test passed: " + applied + " places in " + mixins.length + " classes");
    }

    private static int apply(IMixinTransformer transformer, ClassNode mixin, String target) throws Exception {
        ClassWriter before = new ClassWriter(0);
        node(target).accept(before);
        ClassNode after = new ClassNode();
        byte[] done = transformer.transformClass(MixinEnvironment.getCurrentEnvironment(), target, before.toByteArray());
        new ClassReader(done).accept(after, 0);
        int places = 0;
        for (MethodNode handler : mixin.methods) {
            // Lambdas inside a handler have names of their own.
            if (!handler.name.startsWith("tmoa_outbreak$")) {
                continue;
            }
            List<String> callers = after.methods.stream().filter(m -> calls(m, handler.name)).map(m -> m.name).toList();
            if (callers.size() != 1) {
                throw new IllegalStateException(handler.name + " is called from " + callers + " in " + target);
            }
            System.out.println("  " + handler.name.substring(14) + " in " + target + "." + callers.get(0));
            places++;
        }
        for (MethodNode method : after.methods) {
            new Analyzer<>(new BasicVerifier()).analyze(after.name, method);
        }
        return places;
    }

    private static boolean calls(MethodNode method, String handler) {
        for (var step : method.instructions) {
            if (step instanceof MethodInsnNode call && call.name.endsWith("$" + handler)) {
                return true;
            }
        }
        return false;
    }

    private static ClassNode node(String name) throws IOException {
        try (InputStream in = MixinTest.class.getClassLoader().getResourceAsStream(name.replace('.', '/') + ".class")) {
            if (in == null) {
                throw new IOException("no class " + name);
            }
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, 0);
            return node;
        }
    }

    /** What Mixin asks its host for. Found through META-INF/services, which tools/check.py writes. */
    public static final class Service extends MixinServiceAbstract implements IClassProvider, IClassBytecodeProvider {
        @Override
        public void offer(IMixinInternal internal) {
            if (internal instanceof IMixinTransformerFactory found) {
                factory = found;
            }
            super.offer(internal);
        }

        @Override
        public String getName() {
            return "OutbreakTest";
        }

        @Override
        public boolean isValid() {
            return true;
        }

        @Override
        public MixinEnvironment.CompatibilityLevel getMaxCompatibilityLevel() {
            return MixinEnvironment.CompatibilityLevel.JAVA_21;
        }

        @Override
        public IClassProvider getClassProvider() {
            return this;
        }

        @Override
        public IClassBytecodeProvider getBytecodeProvider() {
            return this;
        }

        @Override
        public ITransformerProvider getTransformerProvider() {
            return null;
        }

        @Override
        public IClassTracker getClassTracker() {
            return null;
        }

        @Override
        public IMixinAuditTrail getAuditTrail() {
            return null;
        }

        @Override
        public Collection<String> getPlatformAgents() {
            return List.of();
        }

        @Override
        public IContainerHandle getPrimaryContainer() {
            return new ContainerHandleVirtual(getName());
        }

        @Override
        public InputStream getResourceAsStream(String name) {
            return MixinTest.class.getClassLoader().getResourceAsStream(name);
        }

        @Override
        public URL[] getClassPath() {
            return new URL[0];
        }

        @Override
        public Class<?> findClass(String name) throws ClassNotFoundException {
            return Class.forName(name);
        }

        @Override
        public Class<?> findClass(String name, boolean initialize) throws ClassNotFoundException {
            return Class.forName(name, initialize, MixinTest.class.getClassLoader());
        }

        @Override
        public Class<?> findAgentClass(String name, boolean initialize) throws ClassNotFoundException {
            return findClass(name, initialize);
        }

        @Override
        public ClassNode getClassNode(String name) throws ClassNotFoundException, IOException {
            try {
                return node(name);
            } catch (IOException missing) {
                throw new ClassNotFoundException(name, missing);
            }
        }

        @Override
        public ClassNode getClassNode(String name, boolean transform) throws ClassNotFoundException, IOException {
            return getClassNode(name);
        }

        @Override
        public ClassNode getClassNode(String name, boolean transform, int flags) throws ClassNotFoundException, IOException {
            return getClassNode(name);
        }
    }

    /** The shared notes of Mixin and MixinExtras. */
    public static final class Properties implements IGlobalPropertyService {
        private final Map<String, Object> values = new HashMap<>();

        /** A name of one note. */
        record Key(String name) implements IPropertyKey {
        }

        @Override
        public IPropertyKey resolveKey(String name) {
            return new Key(name);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T getProperty(IPropertyKey key) {
            return (T) values.get(((Key) key).name);
        }

        @Override
        public void setProperty(IPropertyKey key, Object value) {
            values.put(((Key) key).name, value);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T getProperty(IPropertyKey key, T other) {
            return (T) values.getOrDefault(((Key) key).name, other);
        }

        @Override
        public String getPropertyString(IPropertyKey key, String other) {
            return String.valueOf(getProperty(key, other));
        }
    }
}