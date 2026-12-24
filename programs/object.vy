
define Cow inherit Animal {
    int milk = 500;
}

define Animal {
    int x = 100;
    int y = 10;
    Food food = new Food();
}

define Food {
    int value = 11110;
    int char = 88;
}


int main() {
    Cow cowObject = new Cow();

    print(cowObject.x);
    print(cowObject.y);
    print(cowObject.milk);

    Food food = cowObject.food;
    print(food.value);

    return 0;
}