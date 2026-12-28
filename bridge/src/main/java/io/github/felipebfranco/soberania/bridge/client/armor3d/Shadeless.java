package io.github.felipebfranco.soberania.bridge.client.armor3d;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** What shines has no side in the shade: every face goes out as if it looked up, where the light of the game is whole. */
record Shadeless(VertexConsumer to) implements VertexConsumer {
    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        to.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        to.setColor(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        to.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        to.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        to.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        to.setNormal(0, 1, 0);
        return this;
    }
}
