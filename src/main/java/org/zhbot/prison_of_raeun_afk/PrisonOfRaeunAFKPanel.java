package org.zhbot.prison_of_raeun_afk;

import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.Notifier;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.ProgressBarComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

import javax.inject.Inject;
import java.awt.*;

public class PrisonOfRaeunAFKPanel extends OverlayPanel {
    private static final long MILLIS_PER_TICK = 600;

    private final Client client;
    private final Notifier notifier;
    private final PrisonOfRaeunAFKPlugin plugin;
    private final PrisonOfRaeunAFKConfig config;
    private final ProgressBarComponent progressBar = new ProgressBarComponent();

    private boolean wasLoggedOut = false;
    private int skipBusy = 0;
    private Obstacle obstacle = null;
    private int totalTicks = -1;
    private int ticksAtStart = -1;
    private int startTick = -1;
    private long startMS = -1;

    private Obstacle.AutoJump autoJump = null;
    private boolean wasJumping = false;
    private int jumpingStartTick = -1;
    private boolean trackingSteppingStones = false;

    @Inject
    private PrisonOfRaeunAFKPanel(Client client, Notifier notifier, PrisonOfRaeunAFKPlugin plugin, PrisonOfRaeunAFKConfig config)
    {
        this.client = client;
        this.notifier = notifier;
        this.plugin = plugin;
        this.config = config;

        setPosition(OverlayPosition.TOP_LEFT);
        progressBar.setMinimum(0);
        progressBar.setLabelDisplayMode(ProgressBarComponent.LabelDisplayMode.TEXT_ONLY);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (!plugin.isInsidePrison())
            return null;

        if (obstacle == null)
            return null;

        panelComponent.getChildren().clear();

        if (config.overlayPanelTitle())
            panelComponent.getChildren().add(TitleComponent.builder()
                    .text(obstacle.getName())
                    .color(Color.GREEN)
                    .build());

        switch (config.overlayPanelMode())
        {
            case TICKS:
                final var ticks = client.getTickCount() - startTick - 1;
                final var ticksLeft = ticksAtStart - ticks;
                final var ticksElapsed = totalTicks - ticksLeft;

                final var ticksProgress = config.overlayPanelReversed() ? ticksLeft : ticksElapsed;

                progressBar.setMaximum(totalTicks);
                progressBar.setValue(Math.max(0, Math.min(ticksProgress, totalTicks)));
                progressBar.setCenterLabel(ticksLeft + (ticksLeft == 1 ? " tick" : " ticks"));

                break;
            case SECONDS:
                final var totalMillis = totalTicks * MILLIS_PER_TICK;
                final var millis = System.currentTimeMillis() - startMS;
                final var millisLeft = ticksAtStart * MILLIS_PER_TICK - millis;
                final var millisElapsed = totalMillis - millisLeft;

                final var millisProgress = config.overlayPanelReversed() ? millisLeft : millisElapsed;

                progressBar.setMaximum(totalMillis);
                progressBar.setValue(Math.max(0, (int) Math.min(millisProgress, totalMillis)));
                progressBar.setCenterLabel(millisLeft > 0 ? String.format("%.1f seconds", millisLeft / 1000.0) : "Finishing...");
                break;
        }

        panelComponent.getChildren().add(progressBar);

        return super.render(graphics);
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        switch (event.getGameState())
        {
            case HOPPING:
            case LOGIN_SCREEN:
                setObstacle(null);
            case LOGGING_IN:
                wasLoggedOut = true;
                break;
            case LOGGED_IN:
                if (wasLoggedOut)
                {
                    skipBusy = 2;
                    wasLoggedOut = false;
                }
                break;
            case LOADING:
                if (wasLoggedOut)
                    skipBusy = 2;
                break;
        }
    }

    @Subscribe
    public void onVarbitChanged(VarbitChanged event)
    {
        if (event.getVarbitId() != VarbitID.BUSY)
            return;

        if (skipBusy > 0)
        {
            skipBusy--;
            return;
        }

        if (!plugin.isInsidePrison())
            return;

        var player = client.getLocalPlayer();
        if (player == null)
            return;

        var location = player.getWorldLocation();
        if (location == null)
            return;

        if (event.getValue() == 0)
        {
            if (config.debug() && obstacle != null)
            {
                var ticksTaken = client.getTickCount() - startTick;
                if (ticksTaken != obstacle.getTicks())
                    client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "Mismatched tick count on " + obstacle.getName() + ". Expected " + obstacle.getTicks() + ", got " + ticksTaken, null);
            }

            setObstacle(null);

            var obstacle = Obstacle.getByEndPoint(location);
            if (obstacle == null)
            {
                if (config.debug())
                    client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "Unknown end location. X=" + location.getX() + ", Y=" + location.getY(), null);
                return;
            }

            if (config.enabledObstacles().contains(obstacle))
            	notifier.notify(config.obstacleCompleteNotifications(), "Obstacle \"" + obstacle.getName() + "\" complete");
        }
        else
        {
            var nextObstacle = Obstacle.getByStartPoint(location);
            if (nextObstacle == null)
            {
                if (autoJump != null)
                    setObstacle(null);

                if (config.debug())
                    client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "Unknown start location. X=" + location.getX() + ", Y=" + location.getY(), null);
                return;
            }

            if (nextObstacle.getTicks() > 1)
            {
                if (this.obstacle == nextObstacle && this.autoJump != null)
                {
                    this.autoJump = null;
                    this.ticksAtStart = nextObstacle.getTicks();
                    this.startTick = client.getTickCount();
                    this.startMS = System.currentTimeMillis();
                }
                else
                {
                    setObstacle(nextObstacle);
                }
            }
            else if (autoJump != null)
            {
                setObstacle(null);
            }
        }
    }

    @Subscribe
    public void onAnimationChanged(AnimationChanged event)
    {
        if (!plugin.isInsidePrison())
            return;

        final var player = client.getLocalPlayer();
        if (player == null || player != event.getActor())
            return;

        final var animationID = player.getAnimation();
        switch (animationID)
        {
            case AnimationID.HUMAN_YAMA_SHORTJUMP02:
                if (trackingSteppingStones)
                    jumpingStartTick = client.getTickCount();
                break;
            case AnimationID.POR_JUMP_TO_SIDEWALL:
                break;
            case AnimationID.POR_HUMAN_LAND_150:
                if (wasJumping)
                {
                    jumpingStartTick = -1;

                    final var location = player.getWorldLocation();
                    final var stone = Obstacle.SteppingStone.getByLocation(location);
                    setSteppingStone(stone);
                }
                break;
            case AnimationID.POR_HUMAN_LAND_120:
                if (wasJumping)
                {
                    final var location = player.getWorldLocation();
                    final var nextAutoJump = Obstacle.AutoJump.getByLocation(location);
                    if (nextAutoJump != null)
                        setAutoJump(nextAutoJump);
                    else if (autoJump != null)
                        setObstacle(null);
                }
                break;
            case -1:
                if (wasJumping && trackingSteppingStones)
                {
                    setSteppingStone(null);

                    if (config.enabledObstacles().contains(Obstacle.STEPPING_STONES))
                        notifier.notify(config.obstacleCompleteNotifications(), "Obstacle \"" + Obstacle.STEPPING_STONES.getName() + "\" complete");
                }

                jumpingStartTick = -1;
                break;
            default:
                if (autoJump != null)
                    setObstacle(null);
                break;
        }

        wasJumping = animationID == AnimationID.HUMAN_YAMA_SHORTJUMP02;
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        if (!plugin.isInsidePrison())
            return;

        if (trackingSteppingStones && jumpingStartTick != -1 && client.getTickCount() - jumpingStartTick > 2)
            setSteppingStone(null);

        if (autoJump != null)
        {
            final var player = client.getLocalPlayer();
            final var location = player == null ? null : player.getWorldLocation();
            if (location == null
                    || client.getTickCount() - startTick > autoJump.getMaxStepTicks()
                    || !autoJump.isValidTransitionLocation(location))
            {
                setObstacle(null);
            }
        }
    }

    private void setObstacle(Obstacle obstacle)
    {
        this.obstacle = obstacle;

        if (obstacle != Obstacle.STEPPING_STONES)
        {
            this.trackingSteppingStones = false;
            this.jumpingStartTick = -1;
        }

        this.autoJump = null;

        if (obstacle != null)
        {
            this.totalTicks = obstacle.getTicks();
            this.ticksAtStart = obstacle.getTicks();
            this.startTick = client.getTickCount();
            this.startMS = System.currentTimeMillis();
        }
        else
        {
            this.totalTicks = -1;
            this.ticksAtStart = -1;
            this.startTick = -1;
            this.startMS = -1;
        }
    }

    private void setSteppingStone(Obstacle.SteppingStone steppingStone)
    {
        if (steppingStone == null)
        {
            setObstacle(null);
            return;
        }

        this.trackingSteppingStones = true;
        this.autoJump = null;
        this.obstacle = Obstacle.STEPPING_STONES;
        this.totalTicks = Obstacle.STEPPING_STONES.getTicks();
        this.ticksAtStart = steppingStone.getTicksRemaining();
        this.startTick = client.getTickCount();
        this.startMS = System.currentTimeMillis();
    }

    private void setAutoJump(Obstacle.AutoJump autoJump)
    {
        final var nextObstacle = autoJump.getObstacle();
        if (this.obstacle != nextObstacle || this.autoJump == null)
            this.totalTicks = autoJump.getTotalTicks();

        this.trackingSteppingStones = false;
        this.jumpingStartTick = -1;
        this.obstacle = nextObstacle;
        this.autoJump = autoJump;
        this.ticksAtStart = autoJump.getTicksRemaining();
        this.startTick = client.getTickCount();
        this.startMS = System.currentTimeMillis();
    }
}
