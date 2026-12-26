
define Vector2 {

    int x = 0;
    int y = 0;

    void setX(int x) {
        this.x = x;
        return;
    }

    void setY(int y) {
        this.y = y;
        return;
    }

    int getX() {
        return this.x;
    }

    int getY() {
        return this.y;
    }
}

int main() {
    Vector2 v = new Vector2();

    v.setX(10);
    print(v.getX());

    print(v.referenceCount);

    return 0;
}