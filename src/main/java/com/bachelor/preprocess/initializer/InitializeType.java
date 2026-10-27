package com.bachelor.preprocess.initializer;

import com.bachelor.preprocess.*;

@SuppressWarnings("ClassCanBeRecord")
public class InitializeType implements Runnable {
    private final int index;
    private final TreeNode[] T;

    public InitializeType(int index, InputArray inputArray) {
        this.index = index;
        this.T = inputArray.getT();
    }

    @Override
    public void run() {

        int iFather = T[index].getFather();

        if (iFather >= 0) {
            int edgeLabel = T[index].getEdgeLabel();
            if (edgeLabel > 0) {
                T[iFather].tour[edgeLabel].setType(NodeType.DUMMY);
            }
        }

        int currentOutDegree = T[index].arity();
        if (currentOutDegree == 0) {
            T[index].tour[0].setType(NodeType.LEAF);
        } else {
            T[index].tour[0].setType(NodeType.FIRST);
            T[index].tour[currentOutDegree].setType(NodeType.LAST);
        }
    }
}
