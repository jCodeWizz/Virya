
define Cow  {
    int x = 0;
    int y = 0;
}


int main() {

    Cow cow = new Cow();
    cow.x = 10;
    print(cow.x);
    cow = new Cow();
    print(cow.x);
    return 0;
}
