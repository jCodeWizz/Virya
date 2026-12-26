
define Cow {

    int x = 10;
    int y = 20;
    int speed = 5;

    void move() {
        this.x += this.speed;
        this.y += this.speed;
        return;
    }

}

int main() {
    Cow cow = new Cow();
    cow.move();
    print(cow.x);
    print(cow.y);

    return 0;
}