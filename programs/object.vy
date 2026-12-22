
define Cow {

    int x = 0;
    int y = 0;

}

int main() {
    Cow cow1 = new Cow();
    Cow cow2 = new Cow();

    cow1.x = 10;
    cow2.x = 40;

    print(cow1.x);
    print(cow2.x);

    return 0;
}