
define Animal {

    int x = 0;
    int y = 0;

    int getX() {
        return this.x;
    }

    int getY() {
        return this.y;
    }

}

define Cow inherit Animal {

    int milk = 0;

    int getMilk() {
        return this.milk;
    }

    int getGrowth() {
        return -1;
    }
}

define BabyCow inherit Cow {
    int growth = 10;

    int getGrowth() {
        return this.growth;
    }
}

int main() {
    BabyCow instance1 = new BabyCow();

    instance1.x = 1;
    instance1.y = 2;
    instance1.milk = 3;

    print(instance1.getX());
    print(instance1.getY());
    print(instance1.getMilk());
    print(instance1.getGrowth());

    return 0;
}