define Vec2 {

    int[] v = new int[2];

    int getX() {
        return this.v[0];
    }

    int getY() {
        return this.v[1];
    }

    int[] getV() {
        return this.v;
    }
}

int main() {
    Vec2 vec = new Vec2();
    vec.v[0] = 1;
    vec.v[1] = 2;

    print(vec.getX());
    print(vec.getY());

    print(vec.getV()[0]);
    print(vec.getV()[1]);

    return 0;
}