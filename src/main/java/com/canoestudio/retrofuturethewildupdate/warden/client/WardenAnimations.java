package com.canoestudio.retrofuturethewildupdate.warden.client;

import com.canoestudio.retrofuturecore.client.anim.AnimationChannel;
import com.canoestudio.retrofuturecore.client.anim.AnimationDefinition;
import com.canoestudio.retrofuturecore.client.anim.Keyframe;
import com.canoestudio.retrofuturecore.client.anim.AnimationChannel.Interpolations;
import com.canoestudio.retrofuturecore.client.anim.AnimationChannel.Targets;

import static com.canoestudio.retrofuturecore.client.anim.KeyframeAnimations.degreeVec;
import static com.canoestudio.retrofuturecore.client.anim.KeyframeAnimations.posVec;

public final class WardenAnimations {

    private WardenAnimations() {
    }

    public static final AnimationDefinition WARDEN_EMERGE = AnimationDefinition.withLength(6.68F)
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, degreeVec(0.0F, 0.0F, -22.5F), Interpolations.CATMULLROM),
             new Keyframe(1.2F, degreeVec(0.0F, 0.0F, -7.5F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, degreeVec(0.0F, 0.0F, 10.0F), Interpolations.CATMULLROM),
             new Keyframe(1.8F, degreeVec(0.0F, 0.0F, 10.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, degreeVec(0.0F, 0.0F, 10.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(0.0F, 0.0F, 10.0F), Interpolations.CATMULLROM),
             new Keyframe(3.76F, degreeVec(25.0F, 0.0F, -7.5F), Interpolations.CATMULLROM),
             new Keyframe(3.92F, degreeVec(35.0F, 0.0F, -7.5F), Interpolations.CATMULLROM),
             new Keyframe(4.08F, degreeVec(25.0F, 0.0F, -7.5F), Interpolations.CATMULLROM),
             new Keyframe(4.44F, degreeVec(47.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, degreeVec(47.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.68F, degreeVec(47.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, degreeVec(70.0F, 0.0F, 2.5F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, degreeVec(70.0F, 0.0F, 2.5F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, -63.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, posVec(0.0F, -56.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.2F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.8F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.16F, posVec(0.0F, -27.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.76F, posVec(0.0F, -14.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.92F, posVec(0.0F, -11.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.08F, posVec(0.0F, -14.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.44F, posVec(0.0F, -6.0F, -3.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, posVec(0.0F, -4.0F, -3.0F), Interpolations.CATMULLROM),
             new Keyframe(4.68F, posVec(0.0F, -6.0F, -3.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, posVec(0.0F, -3.0F, -4.0F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, posVec(0.0F, -3.0F, -4.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.92F, degreeVec(0.74F, 0.0F, -40.38F), Interpolations.CATMULLROM),
             new Keyframe(1.16F, degreeVec(-67.5F, 0.0F, -2.5F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, degreeVec(-67.5F, 0.0F, -2.5F), Interpolations.CATMULLROM),
             new Keyframe(1.32F, degreeVec(-47.5F, 0.0F, -2.5F), Interpolations.CATMULLROM),
             new Keyframe(1.4F, degreeVec(-67.5F, 0.0F, -2.5F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, degreeVec(-67.5F, 0.0F, 15.0F), Interpolations.CATMULLROM),
             new Keyframe(1.76F, degreeVec(-67.5F, 0.0F, -5.0F), Interpolations.CATMULLROM),
             new Keyframe(1.84F, degreeVec(-52.5F, 0.0F, -5.0F), Interpolations.CATMULLROM),
             new Keyframe(1.92F, degreeVec(-67.5F, 0.0F, -5.0F), Interpolations.CATMULLROM),
             new Keyframe(2.64F, degreeVec(-17.5F, 0.0F, -10.0F), Interpolations.CATMULLROM),
             new Keyframe(3.76F, degreeVec(70.0F, 0.0F, 12.5F), Interpolations.CATMULLROM),
             new Keyframe(4.04F, degreeVec(70.0F, 0.0F, 12.5F), Interpolations.CATMULLROM),
             new Keyframe(4.12F, degreeVec(80.0F, 0.0F, 12.5F), Interpolations.CATMULLROM),
             new Keyframe(4.24F, degreeVec(70.0F, 0.0F, 12.5F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, degreeVec(77.5F, 0.0F, -2.5F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, posVec(-8.0F, -11.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.92F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, posVec(0.0F, 0.47F, -0.95F), Interpolations.CATMULLROM),
             new Keyframe(1.32F, posVec(0.0F, 0.47F, -0.95F), Interpolations.CATMULLROM),
             new Keyframe(1.4F, posVec(0.0F, 0.47F, -0.95F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, posVec(0.0F, 1.0F, -2.0F), Interpolations.CATMULLROM),
             new Keyframe(1.76F, posVec(0.0F, 1.0F, -2.0F), Interpolations.CATMULLROM),
             new Keyframe(1.84F, posVec(0.0F, 1.0F, -2.0F), Interpolations.CATMULLROM),
             new Keyframe(1.92F, posVec(0.0F, 1.0F, -2.0F), Interpolations.CATMULLROM),
             new Keyframe(2.64F, posVec(0.0F, -2.0F, -2.0F), Interpolations.CATMULLROM),
             new Keyframe(3.76F, posVec(0.0F, -4.0F, 1.0F), Interpolations.CATMULLROM),
             new Keyframe(4.04F, posVec(0.0F, -1.0F, 1.0F), Interpolations.CATMULLROM),
             new Keyframe(4.12F, posVec(0.0F, -1.0F, 1.0F), Interpolations.CATMULLROM),
             new Keyframe(4.24F, posVec(0.0F, -1.0F, 1.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, posVec(0.0F, -1.0F, 1.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_ear",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_ear",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_ear",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_ear",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.2F, degreeVec(-152.5F, 2.5F, 7.5F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, degreeVec(-180.0F, 12.5F, -10.0F), Interpolations.CATMULLROM),
             new Keyframe(1.8F, degreeVec(-90.0F, 12.5F, -10.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, degreeVec(-90.0F, 12.5F, -10.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(-90.0F, 12.5F, -10.0F), Interpolations.CATMULLROM),
             new Keyframe(3.08F, degreeVec(-95.0F, 12.5F, -10.0F), Interpolations.CATMULLROM),
             new Keyframe(3.24F, degreeVec(-83.93F, 3.93F, 5.71F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, degreeVec(-80.0F, 7.5F, 17.5F), Interpolations.CATMULLROM),
             new Keyframe(3.76F, degreeVec(-67.5F, 2.5F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.08F, degreeVec(-67.5F, 2.5F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.44F, degreeVec(-55.0F, 2.5F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, degreeVec(-60.0F, 2.5F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.68F, degreeVec(-55.0F, 2.5F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, degreeVec(-67.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.56F, degreeVec(-50.45F, 0.0F, 2.69F), Interpolations.CATMULLROM),
             new Keyframe(6.08F, degreeVec(-62.72F, 0.0F, 4.3F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.2F, posVec(0.0F, -21.0F, 9.0F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, posVec(2.0F, -2.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.8F, posVec(2.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, posVec(2.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, posVec(2.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.08F, posVec(2.0F, -2.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.24F, posVec(2.0F, 2.71F, 3.86F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, posVec(2.0F, 1.0F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(3.76F, posVec(2.0F, 3.0F, 3.0F), Interpolations.CATMULLROM),
             new Keyframe(4.08F, posVec(2.0F, 3.0F, 3.0F), Interpolations.CATMULLROM),
             new Keyframe(4.44F, posVec(2.67F, 4.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, posVec(2.67F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.68F, posVec(2.67F, 4.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, posVec(0.67F, 3.0F, 4.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.12F, degreeVec(-167.5F, -17.5F, -7.5F), Interpolations.CATMULLROM),
             new Keyframe(0.6F, degreeVec(-167.5F, -17.5F, -7.5F), Interpolations.CATMULLROM),
             new Keyframe(0.88F, degreeVec(-175.0F, -17.5F, 15.0F), Interpolations.CATMULLROM),
             new Keyframe(1.16F, degreeVec(-190.0F, -17.5F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(1.28F, degreeVec(-90.0F, -5.0F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, degreeVec(-90.0F, -17.5F, -12.5F), Interpolations.CATMULLROM),
             new Keyframe(1.8F, degreeVec(-90.0F, -17.5F, -12.5F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, degreeVec(-90.0F, -17.5F, -12.5F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(-90.0F, -17.5F, -12.5F), Interpolations.CATMULLROM),
             new Keyframe(3.04F, degreeVec(-81.29F, -10.64F, -14.21F), Interpolations.CATMULLROM),
             new Keyframe(3.16F, degreeVec(-83.5F, -5.5F, -15.5F), Interpolations.CATMULLROM),
             new Keyframe(3.76F, degreeVec(-62.5F, -7.5F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(3.92F, degreeVec(-58.75F, -3.75F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(4.08F, degreeVec(-55.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.44F, degreeVec(-52.5F, 0.0F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, degreeVec(-50.0F, 0.0F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(4.68F, degreeVec(-52.5F, 0.0F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, degreeVec(-72.5F, -2.5F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(5.56F, degreeVec(-57.5F, -4.54F, 2.99F), Interpolations.CATMULLROM),
             new Keyframe(6.08F, degreeVec(-70.99F, -5.77F, 1.78F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.12F, posVec(0.0F, -8.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.6F, posVec(0.0F, -8.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.88F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.2F, posVec(-2.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, posVec(-4.0F, 3.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.8F, posVec(-4.0F, 3.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, posVec(-4.0F, 3.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, posVec(-4.0F, 3.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.04F, posVec(-3.23F, 5.7F, 4.97F), Interpolations.CATMULLROM),
             new Keyframe(3.16F, posVec(-1.49F, 2.22F, 5.25F), Interpolations.CATMULLROM),
             new Keyframe(3.76F, posVec(-1.14F, 1.71F, 1.86F), Interpolations.CATMULLROM),
             new Keyframe(3.92F, posVec(-1.14F, 1.21F, 3.86F), Interpolations.CATMULLROM),
             new Keyframe(4.08F, posVec(-1.14F, 2.71F, 4.86F), Interpolations.CATMULLROM),
             new Keyframe(4.44F, posVec(-1.0F, 1.0F, 3.0F), Interpolations.CATMULLROM),
             new Keyframe(4.56F, posVec(0.0F, 1.0F, 1.0F), Interpolations.CATMULLROM),
             new Keyframe(4.68F, posVec(0.0F, 1.0F, 3.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, posVec(-2.0F, 0.0F, 4.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_leg",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.32F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.48F, degreeVec(55.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.6F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_leg",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, -63.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, posVec(0.0F, -56.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.2F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.8F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, posVec(0.0F, -22.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.76F, posVec(0.0F, -12.28F, 2.48F), Interpolations.CATMULLROM),
             new Keyframe(3.92F, posVec(0.0F, -9.28F, 2.48F), Interpolations.CATMULLROM),
             new Keyframe(4.08F, posVec(0.0F, -12.28F, 2.48F), Interpolations.CATMULLROM),
             new Keyframe(4.32F, posVec(0.0F, -4.14F, 4.14F), Interpolations.CATMULLROM),
             new Keyframe(4.48F, posVec(0.0F, -0.57F, -8.43F), Interpolations.CATMULLROM),
             new Keyframe(4.6F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_leg",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.84F, degreeVec(20.0F, 0.0F, -17.5F), Interpolations.CATMULLROM),
             new Keyframe(4.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.68F, degreeVec(20.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.84F, degreeVec(10.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_leg",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, -63.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.52F, posVec(0.0F, -56.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.2F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.68F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.8F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, posVec(0.0F, -32.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.36F, posVec(0.0F, -22.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.84F, posVec(-4.0F, 2.0F, -7.0F), Interpolations.CATMULLROM),
             new Keyframe(4.0F, posVec(-4.0F, 0.0F, -5.0F), Interpolations.CATMULLROM),
             new Keyframe(4.68F, posVec(-4.0F, 0.0F, -9.0F), Interpolations.CATMULLROM),
             new Keyframe(4.84F, posVec(-2.0F, 2.0F, -3.5F), Interpolations.CATMULLROM),
             new Keyframe(5.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(5.8F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(6.64F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .build();
    public static final AnimationDefinition WARDEN_DIG = AnimationDefinition.withLength(5.0F)
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.25F, degreeVec(4.13441F, 0.94736F, 1.2694F), Interpolations.CATMULLROM),
             new Keyframe(0.5F, degreeVec(50.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, degreeVec(54.45407F, -13.53935F, -18.14183F), Interpolations.CATMULLROM),
             new Keyframe(1.0417F, degreeVec(59.46442F, -10.8885F, 35.7954F), Interpolations.CATMULLROM),
             new Keyframe(1.3333F, degreeVec(82.28261F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.625F, degreeVec(53.23606F, 10.04715F, -29.72932F), Interpolations.CATMULLROM),
             new Keyframe(2.2083F, degreeVec(-17.71739F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.5417F, degreeVec(112.28261F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.6667F, degreeVec(116.06889F, 5.11581F, -24.50117F), Interpolations.CATMULLROM),
             new Keyframe(2.8333F, degreeVec(121.56244F, -4.17248F, 19.57737F), Interpolations.CATMULLROM),
             new Keyframe(3.0417F, degreeVec(138.5689F, 5.11581F, -24.50117F), Interpolations.CATMULLROM),
             new Keyframe(3.25F, degreeVec(144.06244F, -4.17248F, 19.57737F), Interpolations.CATMULLROM),
             new Keyframe(3.375F, degreeVec(147.28261F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.625F, degreeVec(147.28261F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.875F, degreeVec(134.36221F, 8.81113F, -8.90172F), Interpolations.CATMULLROM),
             new Keyframe(4.0417F, degreeVec(132.05966F, -8.35927F, 9.70506F), Interpolations.CATMULLROM),
             new Keyframe(4.25F, degreeVec(134.36221F, 8.81113F, -8.90172F), Interpolations.CATMULLROM),
             new Keyframe(4.5F, degreeVec(147.5F, 0.0F, 0.0F), Interpolations.LINEAR)
          )
       )
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.5F, posVec(0.0F, -16.48454F, -6.5784F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, posVec(0.0F, -16.48454F, -6.5784F), Interpolations.CATMULLROM),
             new Keyframe(1.0417F, posVec(0.0F, -16.97F, -7.11F), Interpolations.CATMULLROM),
             new Keyframe(1.625F, posVec(0.0F, -13.97F, -7.11F), Interpolations.CATMULLROM),
             new Keyframe(2.2083F, posVec(0.0F, -11.48454F, -0.5784F), Interpolations.CATMULLROM),
             new Keyframe(2.5417F, posVec(0.0F, -16.48454F, -6.5784F), Interpolations.CATMULLROM),
             new Keyframe(2.6667F, posVec(0.0F, -20.27F, -5.42F), Interpolations.CATMULLROM),
             new Keyframe(3.375F, posVec(0.0F, -21.48454F, -5.5784F), Interpolations.CATMULLROM),
             new Keyframe(4.0417F, posVec(0.0F, -22.48454F, -5.5784F), Interpolations.CATMULLROM),
             new Keyframe(4.5F, posVec(0.0F, -40.0F, -8.0F), Interpolations.LINEAR)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.6667F, degreeVec(12.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.2083F, degreeVec(12.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.75F, degreeVec(45.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.375F, degreeVec(-22.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.5417F, degreeVec(67.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.375F, degreeVec(67.5F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.375F, posVec(0.0F, 0.0F, 0.0F), Interpolations.LINEAR)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.5F, degreeVec(-101.8036F, -21.29587F, 30.61478F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, degreeVec(-101.8036F, -21.29587F, 30.61478F), Interpolations.CATMULLROM),
             new Keyframe(1.0F, degreeVec(48.7585F, -17.61941F, 9.9865F), Interpolations.CATMULLROM),
             new Keyframe(1.1667F, degreeVec(48.7585F, -17.61941F, 9.9865F), Interpolations.CATMULLROM),
             new Keyframe(1.4583F, degreeVec(-101.8036F, -21.29587F, 30.61478F), Interpolations.CATMULLROM),
             new Keyframe(1.75F, degreeVec(-89.04994F, -4.19657F, -1.47845F), Interpolations.CATMULLROM),
             new Keyframe(2.2083F, degreeVec(-158.30728F, 3.7152F, -1.52352F), Interpolations.CATMULLROM),
             new Keyframe(2.5417F, degreeVec(-89.04994F, -4.19657F, -1.47845F), Interpolations.CATMULLROM),
             new Keyframe(4.375F, degreeVec(-120.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, posVec(2.22F, 0.0F, 0.86F), Interpolations.CATMULLROM),
             new Keyframe(1.0F, posVec(3.12F, 0.0F, 4.29F), Interpolations.CATMULLROM),
             new Keyframe(2.2083F, posVec(1.0F, 0.0F, 4.0F), Interpolations.CATMULLROM),
             new Keyframe(4.375F, posVec(0.0F, 0.0F, 4.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.2917F, degreeVec(-63.89288F, -0.52011F, 2.09491F), Interpolations.CATMULLROM),
             new Keyframe(0.5F, degreeVec(-63.89288F, -0.52011F, 2.09491F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, degreeVec(-62.87857F, 15.15061F, 9.97445F), Interpolations.CATMULLROM),
             new Keyframe(0.9167F, degreeVec(-86.93642F, 17.45026F, 4.05284F), Interpolations.CATMULLROM),
             new Keyframe(1.1667F, degreeVec(-86.93642F, 17.45026F, 4.05284F), Interpolations.CATMULLROM),
             new Keyframe(1.4583F, degreeVec(-86.93642F, 17.45026F, 4.05284F), Interpolations.CATMULLROM),
             new Keyframe(1.6667F, degreeVec(63.0984F, 8.83573F, -8.71284F), Interpolations.CATMULLROM),
             new Keyframe(1.8333F, degreeVec(35.5984F, 8.83573F, -8.71284F), Interpolations.CATMULLROM),
             new Keyframe(2.2083F, degreeVec(-153.27473F, -0.02953F, 3.5235F), Interpolations.CATMULLROM),
             new Keyframe(2.5417F, degreeVec(-87.07754F, -0.02625F, 3.132F), Interpolations.CATMULLROM),
             new Keyframe(4.375F, degreeVec(-120.0F, 0.0F, 0.0F), Interpolations.LINEAR)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.5F, posVec(-0.28F, 5.0F, 10.0F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, posVec(-1.51F, 4.35F, 4.33F), Interpolations.CATMULLROM),
             new Keyframe(0.9167F, posVec(-0.6F, 3.61F, 4.63F), Interpolations.CATMULLROM),
             new Keyframe(1.1667F, posVec(-0.6F, 3.61F, 0.63F), Interpolations.CATMULLROM),
             new Keyframe(1.6667F, posVec(-2.85F, -0.1F, 3.33F), Interpolations.CATMULLROM),
             new Keyframe(2.2083F, posVec(-1.0F, 0.0F, 4.0F), Interpolations.CATMULLROM),
             new Keyframe(4.375F, posVec(0.0F, 0.0F, 4.0F), Interpolations.LINEAR)
          )
       )
       .addAnimation(
          "right_leg",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.5F, degreeVec(113.27F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, degreeVec(113.27F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.3333F, degreeVec(113.27F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.5833F, degreeVec(182.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.8333F, degreeVec(120.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.0833F, degreeVec(182.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.2917F, degreeVec(120.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.5F, degreeVec(90.0F, 0.0F, 0.0F), Interpolations.LINEAR)
          )
       )
       .addAnimation(
          "right_leg",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.5F, posVec(0.0F, -13.98F, -2.37F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, posVec(0.0F, -13.98F, -2.37F), Interpolations.CATMULLROM),
             new Keyframe(3.3333F, posVec(0.0F, -13.98F, -2.37F), Interpolations.CATMULLROM),
             new Keyframe(3.5833F, posVec(0.0F, -7.0F, -3.0F), Interpolations.CATMULLROM),
             new Keyframe(3.8333F, posVec(0.0F, -9.0F, -3.0F), Interpolations.CATMULLROM),
             new Keyframe(4.0833F, posVec(0.0F, -16.71F, -3.69F), Interpolations.CATMULLROM),
             new Keyframe(4.2917F, posVec(0.0F, -28.0F, -5.0F), Interpolations.LINEAR)
          )
       )
       .addAnimation(
          "left_leg",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.5F, degreeVec(114.98F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, degreeVec(114.98F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.3333F, degreeVec(114.98F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.5833F, degreeVec(90.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.8333F, degreeVec(172.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.0833F, degreeVec(90.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.2917F, degreeVec(197.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.5F, degreeVec(90.0F, 0.0F, 0.0F), Interpolations.LINEAR)
          )
       )
       .addAnimation(
          "left_leg",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.5F, posVec(0.0F, -14.01F, -2.35F), Interpolations.CATMULLROM),
             new Keyframe(0.7083F, posVec(0.0F, -14.01F, -2.35F), Interpolations.CATMULLROM),
             new Keyframe(3.3333F, posVec(0.0F, -14.01F, -2.35F), Interpolations.CATMULLROM),
             new Keyframe(3.5833F, posVec(0.0F, -5.0F, -4.0F), Interpolations.CATMULLROM),
             new Keyframe(3.8333F, posVec(0.0F, -7.0F, -4.0F), Interpolations.CATMULLROM),
             new Keyframe(4.0833F, posVec(0.0F, -15.5F, -3.76F), Interpolations.CATMULLROM),
             new Keyframe(4.2917F, posVec(0.0F, -28.0F, -5.0F), Interpolations.LINEAR)
          )
       )
       .build();
    public static final AnimationDefinition WARDEN_ROAR = AnimationDefinition.withLength(4.2F)
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, degreeVec(-25.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.6F, degreeVec(32.5F, 0.0F, -7.5F), Interpolations.CATMULLROM),
             new Keyframe(1.84F, degreeVec(38.33F, 0.0F, 2.99F), Interpolations.CATMULLROM),
             new Keyframe(2.08F, degreeVec(40.97F, 0.0F, -4.3F), Interpolations.CATMULLROM),
             new Keyframe(2.36F, degreeVec(44.41F, 0.0F, 6.29F), Interpolations.CATMULLROM),
             new Keyframe(3.0F, degreeVec(47.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, posVec(0.0F, -1.0F, 3.0F), Interpolations.CATMULLROM),
             new Keyframe(1.6F, posVec(0.0F, -3.0F, -6.0F), Interpolations.CATMULLROM),
             new Keyframe(3.0F, posVec(0.0F, -3.0F, -6.0F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, degreeVec(-32.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.6F, degreeVec(-32.5F, 0.0F, -27.5F), Interpolations.CATMULLROM),
             new Keyframe(1.8F, degreeVec(-32.5F, 0.0F, 26.0F), Interpolations.CATMULLROM),
             new Keyframe(2.04F, degreeVec(-32.5F, 0.0F, -27.5F), Interpolations.CATMULLROM),
             new Keyframe(2.44F, degreeVec(-32.5F, 0.0F, 26.0F), Interpolations.CATMULLROM),
             new Keyframe(2.84F, degreeVec(-5.0F, 0.0F, -12.5F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.6F, posVec(0.0F, -2.0F, -6.0F), Interpolations.CATMULLROM),
             new Keyframe(2.2F, posVec(0.0F, -2.0F, -6.0F), Interpolations.CATMULLROM),
             new Keyframe(2.48F, posVec(0.0F, -2.0F, -6.0F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_ear",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.76F, degreeVec(0.0F, 0.0F, -10.85F), Interpolations.CATMULLROM),
             new Keyframe(2.08F, degreeVec(0.0F, 0.0F, 12.5F), Interpolations.CATMULLROM),
             new Keyframe(2.4F, degreeVec(0.0F, 0.0F, -10.85F), Interpolations.CATMULLROM),
             new Keyframe(2.72F, degreeVec(0.0F, 0.0F, 12.5F), Interpolations.CATMULLROM),
             new Keyframe(3.0F, degreeVec(0.0F, 0.0F, -10.85F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_ear",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.76F, degreeVec(0.0F, 0.0F, -15.85F), Interpolations.CATMULLROM),
             new Keyframe(2.08F, degreeVec(0.0F, 0.0F, 12.5F), Interpolations.CATMULLROM),
             new Keyframe(2.4F, degreeVec(0.0F, 0.0F, -15.85F), Interpolations.CATMULLROM),
             new Keyframe(2.72F, degreeVec(0.0F, 0.0F, 12.5F), Interpolations.CATMULLROM),
             new Keyframe(3.0F, degreeVec(0.0F, 0.0F, -15.85F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.72F, degreeVec(-120.0F, 0.0F, -20.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, degreeVec(-77.5F, 3.75F, 15.0F), Interpolations.CATMULLROM),
             new Keyframe(1.48F, degreeVec(67.5F, -32.5F, 20.0F), Interpolations.CATMULLROM),
             new Keyframe(2.48F, degreeVec(37.5F, -32.5F, 25.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(27.6F, -17.1F, 32.5F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.72F, posVec(3.0F, -2.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.48F, posVec(4.0F, -2.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.48F, posVec(4.0F, -2.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.72F, degreeVec(-125.0F, 0.0F, 20.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, degreeVec(-76.25F, -17.5F, -7.5F), Interpolations.CATMULLROM),
             new Keyframe(1.48F, degreeVec(62.5F, 42.5F, -12.5F), Interpolations.CATMULLROM),
             new Keyframe(2.48F, degreeVec(37.5F, 27.5F, -27.5F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(25.0F, 18.4F, -30.0F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.72F, posVec(-3.0F, -2.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.48F, posVec(-4.0F, -2.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.48F, posVec(-4.0F, -2.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(4.2F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .build();
    public static final AnimationDefinition WARDEN_SNIFF = AnimationDefinition.withLength(4.16F)
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.56F, degreeVec(17.5F, 32.5F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.96F, degreeVec(0.0F, 32.5F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.2F, degreeVec(10.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.8F, degreeVec(10.0F, -30.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.32F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.68F, degreeVec(0.0F, 40.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.96F, degreeVec(-22.5F, 40.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.24F, degreeVec(0.0F, 20.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.52F, degreeVec(-35.0F, 20.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.76F, degreeVec(0.0F, 20.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.28F, degreeVec(0.0F, -20.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.88F, degreeVec(0.0F, -20.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.32F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.96F, degreeVec(17.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.2F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.76F, degreeVec(-15.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.32F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.96F, degreeVec(-15.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.2F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.76F, degreeVec(17.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.32F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .build();
    public static final AnimationDefinition WARDEN_ATTACK = AnimationDefinition.withLength(0.33333F)
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.0417F, degreeVec(-22.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.2083F, degreeVec(22.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.3333F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.0417F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.2083F, posVec(0.0F, -1.0F, -2.0F), Interpolations.CATMULLROM),
             new Keyframe(0.3333F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.0417F, degreeVec(22.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.25F, degreeVec(-30.17493F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.3333F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.0417F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.25F, posVec(0.0F, -2.0F, -2.0F), Interpolations.CATMULLROM),
             new Keyframe(0.3333F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.0417F, degreeVec(-120.36119F, 40.78947F, -20.94102F), Interpolations.CATMULLROM),
             new Keyframe(0.1667F, degreeVec(-90.0F, -45.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.3333F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.0417F, posVec(4.0F, 0.0F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(0.1667F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.3333F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.0417F, degreeVec(-120.36119F, -40.78947F, 20.94102F), Interpolations.CATMULLROM),
             new Keyframe(0.1667F, degreeVec(-61.1632F, 42.85882F, 11.52421F), Interpolations.CATMULLROM),
             new Keyframe(0.3333F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.0417F, posVec(-4.0F, 0.0F, 5.0F), Interpolations.CATMULLROM),
             new Keyframe(0.1667F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.3333F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .build();
    public static final AnimationDefinition WARDEN_SONIC_BOOM = AnimationDefinition.withLength(3.0F)
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.0833F, degreeVec(47.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.625F, degreeVec(55.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.9167F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.0F, degreeVec(-32.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.4583F, degreeVec(-32.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.7083F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.875F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "body",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.0833F, posVec(0.0F, -3.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.625F, posVec(0.0F, -4.0F, -1.0F), Interpolations.CATMULLROM),
             new Keyframe(1.9167F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.7083F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.875F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_ribcage",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.5417F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.7917F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.875F, degreeVec(0.0F, 125.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.5F, degreeVec(0.0F, 125.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.6667F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_ribcage",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.5417F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.7917F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.875F, degreeVec(0.0F, -125.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.5F, degreeVec(0.0F, -125.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.6667F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.0F, degreeVec(67.5F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.75F, degreeVec(80.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.9167F, degreeVec(-45.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.5F, degreeVec(-45.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.7083F, degreeVec(-45.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.875F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "head",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.9167F, posVec(0.0F, 0.0F, -3.0F), Interpolations.CATMULLROM),
             new Keyframe(2.5F, posVec(0.0F, 0.0F, -3.0F), Interpolations.CATMULLROM),
             new Keyframe(2.7083F, posVec(0.0F, 0.0F, -3.0F), Interpolations.CATMULLROM),
             new Keyframe(2.875F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.875F, degreeVec(-42.28659F, -32.69813F, -5.00825F), Interpolations.CATMULLROM),
             new Keyframe(1.1667F, degreeVec(-29.83757F, -35.39626F, -45.28089F), Interpolations.CATMULLROM),
             new Keyframe(1.3333F, degreeVec(-29.83757F, -35.39626F, -45.28089F), Interpolations.CATMULLROM),
             new Keyframe(1.6667F, degreeVec(-72.28659F, -32.69813F, -5.00825F), Interpolations.CATMULLROM),
             new Keyframe(1.8333F, degreeVec(35.26439F, -30.0F, 35.26439F), Interpolations.CATMULLROM),
             new Keyframe(1.9167F, degreeVec(73.75484F, -13.0931F, 19.20518F), Interpolations.CATMULLROM),
             new Keyframe(2.5F, degreeVec(73.75484F, -13.0931F, 19.20518F), Interpolations.CATMULLROM),
             new Keyframe(2.75F, degreeVec(58.20713F, -21.1064F, 28.7261F), Interpolations.CATMULLROM),
             new Keyframe(3.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "right_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.8333F, posVec(3.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.75F, posVec(3.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.ROTATION,
             new Keyframe(0.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(0.875F, degreeVec(-33.80694F, 32.31058F, 6.87997F), Interpolations.CATMULLROM),
             new Keyframe(1.1667F, degreeVec(-17.87827F, 34.62115F, 49.02433F), Interpolations.CATMULLROM),
             new Keyframe(1.3333F, degreeVec(-17.87827F, 34.62115F, 49.02433F), Interpolations.CATMULLROM),
             new Keyframe(1.6667F, degreeVec(-51.30694F, 32.31058F, 6.87997F), Interpolations.CATMULLROM),
             new Keyframe(1.8333F, degreeVec(35.26439F, 30.0F, -35.26439F), Interpolations.CATMULLROM),
             new Keyframe(1.9167F, degreeVec(73.75484F, 13.0931F, -19.20518F), Interpolations.CATMULLROM),
             new Keyframe(2.5F, degreeVec(73.75484F, 13.0931F, -19.20518F), Interpolations.CATMULLROM),
             new Keyframe(2.75F, degreeVec(58.20713F, 21.1064F, -28.7261F), Interpolations.CATMULLROM),
             new Keyframe(3.0F, degreeVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .addAnimation(
          "left_arm",
          new AnimationChannel(
             Targets.POSITION,
             new Keyframe(0.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(1.8333F, posVec(-3.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(2.75F, posVec(-3.0F, 0.0F, 0.0F), Interpolations.CATMULLROM),
             new Keyframe(3.0F, posVec(0.0F, 0.0F, 0.0F), Interpolations.CATMULLROM)
          )
       )
       .build();
}
