package meow.binary.scavenger.client.particle;

import it.hurts.shatterbyte.shatterlib.client.particle.ExtendedUIParticle;
import meow.binary.scavenger.client.screen.widget.MobWheel;
import org.joml.Vector2f;

public class LidUIParticle extends ExtendedUIParticle {
    public LidUIParticle(int textureU, int textureV, int lifetime, float xStart, float yStart, Layer layer, float zOffset) {
        super(LidUIParticle.getLidTexture(textureU, textureV), textureV>=2?3:10, lifetime, xStart, yStart, layer, zOffset);
        this.setGravity(0.75f);
        Vector2f dir = new Vector2f(0, -1);
        dir.rotate((float) (textureV>=2 ? Math.toRadians(210) : Math.toRadians(30)));
        this.setDirection(dir);
        this.setRollVelocity(textureV>=2?-5f:5f);
    }

    private static Texture2D getLidTexture(int textureU, int textureV) {
        return new Texture2D(
                MobWheel.BIG_BALLS,
                textureU * 64,
                textureV * 64,
                256, 256,
                64, 64
        );
    }
}
