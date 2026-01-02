package com.yinaicheng.training.demo.blocking_queue;
class Task implements Comparable<Task> {

    private final String name;
    private final int priority;

    public Task(String name, int priority) {
        this.name = name;
        this.priority = priority;
    }

    // 数字越小，优先级越高
    @Override
    public int compareTo(Task other) {
        return Integer.compare(this.priority, other.priority);
    }

    @Override
    public String toString() {
        return name + "(优先级=" + priority + ")";
    }
}
