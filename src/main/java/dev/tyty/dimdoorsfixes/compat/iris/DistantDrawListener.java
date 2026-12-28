package dev.tyty.dimdoorsfixes.compat.iris;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiRenderPass;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeTextureClearEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiCancelableEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;

/**
 * Notes each time Distant Horizons starts on solid terrain. That is the only pass that clears its depth texture, and the
 * pass it skips in ignored dimensions. The transparent pass still runs there, so it must not count.
 */
public final class DistantDrawListener extends DhApiBeforeTextureClearEvent {
    private DistantDrawListener() {
    }

    public static void register() {
        DhApi.events.bind(DhApiBeforeTextureClearEvent.class, new DistantDrawListener());
    }

    @Override
    public void beforeClear(DhApiCancelableEventParam<DhApiRenderParam> event) {
        if (event.value.renderPass != EDhApiRenderPass.TRANSPARENT) {
            DistantDepth.markDrawn();
        }
    }
}