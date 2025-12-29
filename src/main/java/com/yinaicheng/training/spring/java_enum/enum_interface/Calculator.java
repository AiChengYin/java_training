package com.yinaicheng.training.spring.java_enum.enum_interface;
public enum Calculator implements Operation {

    ADD {
        @Override
        public int apply(int a, int b) {
            return a + b;
        }
    },
    SUB {
        @Override
        public int apply(int a, int b) {
            return a - b;
        }
    },
    MUL {
        @Override
        public int apply(int a, int b) {
            return a * b;
        }
    };
}
