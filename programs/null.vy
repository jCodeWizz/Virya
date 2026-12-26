
define Cow {
    int x = 0;
    int y = 0;
}

int main() {

    Cow cow1 = new Cow();
    Cow cow2 = null;

    print(cow1.x);

    cow2 = new Cow();
    print(cow2.x);
    cow2.x = 202;
    print(cow2.x);


    return 0;
}