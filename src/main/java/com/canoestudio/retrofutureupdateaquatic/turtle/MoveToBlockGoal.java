package com.canoestudio.retrofutureupdateaquatic.turtle;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public abstract class MoveToBlockGoal extends EntityAIBase {

    protected final EntityCreature creature;
    public final double movementSpeed;
    protected int runDelay;
    protected int timeoutCounter;
    private int maxStayTicks;
    protected BlockPos destinationBlock = BlockPos.ORIGIN;
    private boolean isAboveDestination;
    private final int searchLength;
    private final int verticalSearchRange;
    protected int verticalSearchStart;

    public MoveToBlockGoal(EntityCreature creature, double speed, int length) {
        this(creature, speed, length, 1);
    }

    public MoveToBlockGoal(EntityCreature creature, double speed, int length, int verticalRange) {
        this.creature = creature;
        this.movementSpeed = speed;
        this.searchLength = length;
        this.verticalSearchStart = 0;
        this.verticalSearchRange = verticalRange;
        this.setMutexBits(5);
    }

    @Override
    public boolean shouldExecute() {
        if (this.runDelay > 0) {
            --this.runDelay;
            return false;
        }
        this.runDelay = getRunDelay(this.creature);
        return searchForDestination();
    }

    protected int getRunDelay(EntityCreature creature) {
        return 200 + creature.getRNG().nextInt(200);
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.timeoutCounter >= -this.maxStayTicks && this.timeoutCounter <= 1200
                && shouldMoveTo(this.creature.world, this.destinationBlock);
    }

    @Override
    public void startExecuting() {
        moveToDestination();
        this.timeoutCounter = 0;
        this.maxStayTicks = this.creature.getRNG().nextInt(this.creature.getRNG().nextInt(1200) + 1200) + 1200;
    }

    protected void moveToDestination() {
        this.creature.getNavigator().tryMoveToXYZ(this.destinationBlock.getX() + 0.5D, this.destinationBlock.getY() + 1,
                this.destinationBlock.getZ() + 0.5D, this.movementSpeed);
    }

    public double getTargetDistance() {
        return 1.0D;
    }

    @Override
    public void updateTask() {
        double reach = getTargetDistance();
        if (this.destinationBlock.up().distanceSqToCenter(this.creature.posX, this.creature.posY, this.creature.posZ) >= reach * reach) {
            this.isAboveDestination = false;
            ++this.timeoutCounter;
            if (shouldMove()) {
                moveToDestination();
            }
        } else {
            this.isAboveDestination = true;
            --this.timeoutCounter;
        }
    }

    public boolean shouldMove() {
        return this.timeoutCounter % 40 == 0;
    }

    protected boolean getIsAboveDestination() {
        return this.isAboveDestination;
    }

    protected boolean searchForDestination() {
        BlockPos origin = new BlockPos(this.creature);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int k = this.verticalSearchStart; k <= this.verticalSearchRange; k = k > 0 ? -k : 1 - k) {
            for (int l = 0; l < this.searchLength; ++l) {
                for (int i1 = 0; i1 <= l; i1 = i1 > 0 ? -i1 : 1 - i1) {
                    for (int j1 = i1 < l && i1 > -l ? l : 0; j1 <= l; j1 = j1 > 0 ? -j1 : 1 - j1) {
                        pos.setPos(origin.getX() + i1, origin.getY() + k - 1, origin.getZ() + j1);
                        if (this.creature.isWithinHomeDistanceFromPosition(pos) && shouldMoveTo(this.creature.world, pos)) {
                            this.destinationBlock = pos.toImmutable();
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    protected abstract boolean shouldMoveTo(World world, BlockPos pos);
}
