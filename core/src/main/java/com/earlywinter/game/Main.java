package com.earlywinter.game;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class Main implements ApplicationListener {
    Texture backgroundTexture;
    Texture bucketTexture;
    Texture dropTexture;
    Sound dropSound;
    Music music;
    SpriteBatch spriteBatch;
    FitViewport viewport;
    BitmapFont font;

    Sprite bucketSprite;
    Vector2 touchPos;
    Array<Sprite> dropSprites;
    Array<Boolean> isHazardList;
    float dropTimer;
    Rectangle bucketRectangle;
    Rectangle dropRectangle;

    int score;
    int highScore;
    int lives;
    boolean isGameOver;

    @Override
    public void create() {
        backgroundTexture = new Texture("background.png");
        bucketTexture = new Texture("bucket.png");
        dropTexture = new Texture("drop.png");
        dropSound = Gdx.audio.newSound(Gdx.files.internal("drop.mp3"));
        music = Gdx.audio.newMusic(Gdx.files.internal("music.mp3"));

        spriteBatch = new SpriteBatch();
        viewport = new FitViewport(8, 5);

        font = new BitmapFont();
        font.setUseIntegerPositions(false);
        font.getData().setScale(0.025f);

        bucketSprite = new Sprite(bucketTexture);
        bucketSprite.setSize(1, 1);
        touchPos = new Vector2();
        dropSprites = new Array<>();
        isHazardList = new Array<>();
        bucketRectangle = new Rectangle();
        dropRectangle = new Rectangle();

        music.setLooping(true);
        music.setVolume(.2f);
        music.play();

        resetGame();
    }

    private void resetGame() {
        score = 0;
        lives = 3;
        isGameOver = false;
        dropTimer = 0;
        dropSprites.clear();
        isHazardList.clear();
        bucketSprite.setX(viewport.getWorldWidth() / 2f - bucketSprite.getWidth() / 2f);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render() {
        input();
        if (!isGameOver) {
            logic();
        }
        draw();
    }

    private void input() {
        if (isGameOver) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.R) || Gdx.input.justTouched()) {
                resetGame();
            }
            return;
        }

        float speed = 4.5f + score * 0.05f;
        float delta = Gdx.graphics.getDeltaTime();

        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) {
            bucketSprite.translateX(speed * delta);
        } else if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) {
            bucketSprite.translateX(-speed * delta);
        }

        if (Gdx.input.isTouched()) {
            touchPos.set(Gdx.input.getX(), Gdx.input.getY());
            viewport.unproject(touchPos);
            bucketSprite.setCenterX(touchPos.x);
        }
    }

    private void logic() {
        float worldWidth = viewport.getWorldWidth();
        float bucketWidth = bucketSprite.getWidth();
        float bucketHeight = bucketSprite.getHeight();

        bucketSprite.setX(MathUtils.clamp(bucketSprite.getX(), 0, worldWidth - bucketWidth));

        float delta = Gdx.graphics.getDeltaTime();
        bucketRectangle.set(bucketSprite.getX(), bucketSprite.getY(), bucketWidth, bucketHeight);

        float fallSpeed = 2.2f + score * 0.08f;

        for (int i = dropSprites.size - 1; i >= 0; i--) {
            Sprite dropSprite = dropSprites.get(i);
            boolean isHazard = isHazardList.get(i);

            dropSprite.translateY(-fallSpeed * delta);
            dropRectangle.set(dropSprite.getX(), dropSprite.getY(), dropSprite.getWidth(), dropSprite.getHeight());

            if (dropSprite.getY() < -dropHeight(dropSprite)) {
                dropSprites.removeIndex(i);
                isHazardList.removeIndex(i);
                if (!isHazard) {
                    lives--;
                    checkGameOver();
                }
            } else if (bucketRectangle.overlaps(dropRectangle)) {
                dropSprites.removeIndex(i);
                isHazardList.removeIndex(i);

                if (isHazard) {
                    lives--;
                    dropSound.play(1f, 0.5f, 0f);
                    checkGameOver();
                } else {
                    score++;
                    if (score > highScore) {
                        highScore = score;
                    }
                    dropSound.play(1f, MathUtils.random(0.95f, 1.15f), 0f);
                }
            }
        }

        float spawnInterval = Math.max(0.35f, 1.0f - score * 0.015f);
        dropTimer += delta;
        if (dropTimer > spawnInterval) {
            dropTimer = 0;
            createDroplet();
        }
    }

    private float dropHeight(Sprite sprite) {
        return sprite.getHeight();
    }

    private void checkGameOver() {
        if (lives <= 0) {
            lives = 0;
            isGameOver = true;
        }
    }

    private void draw() {
        ScreenUtils.clear(Color.BLACK);
        viewport.apply();
        spriteBatch.setProjectionMatrix(viewport.getCamera().combined);
        spriteBatch.begin();

        float worldWidth = viewport.getWorldWidth();
        float worldHeight = viewport.getWorldHeight();

        spriteBatch.draw(backgroundTexture, 0, 0, worldWidth, worldHeight);
        bucketSprite.draw(spriteBatch);

        for (Sprite dropSprite : dropSprites) {
            dropSprite.draw(spriteBatch);
        }

        font.setColor(Color.WHITE);
        font.draw(spriteBatch, "Points: " + score + "  |  Record: " + highScore, 0.2f, worldHeight - 0.2f);
        font.draw(spriteBatch, "HP: " + lives, worldWidth - 1.1f, worldHeight - 0.2f);

        if (isGameOver) {
            font.setColor(Color.YELLOW);
            font.draw(spriteBatch, "ROUND OVER! Result: " + score, 2.1f, worldHeight / 2f + 0.3f);
            font.setColor(Color.WHITE);
            font.draw(spriteBatch, "Press [R] or Click to play again", 2.0f, worldHeight / 2f - 0.2f);
        }

        spriteBatch.end();
    }

    private void createDroplet() {
        float dropWidth = 0.8f;
        float dropHeight = 0.8f;
        float worldWidth = viewport.getWorldWidth();
        float worldHeight = viewport.getWorldHeight();

        boolean isHazard = MathUtils.randomBoolean(0.25f);

        Sprite dropSprite = new Sprite(dropTexture);
        dropSprite.setSize(dropWidth, dropHeight);
        dropSprite.setX(MathUtils.random(0f, worldWidth - dropWidth));
        dropSprite.setY(worldHeight);

        if (isHazard) {
            dropSprite.setColor(Color.SCARLET);
        }

        dropSprites.add(dropSprite);
        isHazardList.add(isHazard);
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void dispose() {
        backgroundTexture.dispose();
        bucketTexture.dispose();
        dropTexture.dispose();
        dropSound.dispose();
        music.dispose();
        spriteBatch.dispose();
        font.dispose();
    }
}
