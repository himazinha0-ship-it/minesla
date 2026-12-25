package dev.minesla.leve.mixin;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Deixa de lado a economia de memória quando outro mod já faz a mesma coisa. */
public final class EscolhaDeMixins implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(String alvo, String mixin) {
        if (mixin.contains(".State")) {
            return !Boolean.getBoolean("minesla_leve.semMemoria") && LoadingModList.get().getModFileById("ferritecore") == null;
        }
        return true;
    }

    @Override
    public void onLoad(String pacote) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> meus, Set<String> outros) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String alvo, ClassNode classe, String mixin, IMixinInfo info) {}

    @Override
    public void postApply(String alvo, ClassNode classe, String mixin, IMixinInfo info) {}
}
