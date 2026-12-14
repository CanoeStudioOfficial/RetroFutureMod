package com.canoestudio.retrofuturecore.shape;

public interface BooleanOp {

    boolean apply(boolean first, boolean second);

    BooleanOp OR = (a, b) -> a || b;
    BooleanOp AND = (a, b) -> a && b;
    BooleanOp ONLY_FIRST = (a, b) -> a && !b;
    BooleanOp ONLY_SECOND = (a, b) -> b && !a;
    BooleanOp NOT_SAME = (a, b) -> a != b;
    BooleanOp FIRST = (a, b) -> a;
    BooleanOp SECOND = (a, b) -> b;
}
