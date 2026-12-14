
int main() {

    int x = 10;
    int y = 0;

    while(isLarger(x, y)) {
        print(x);
        x = x - 1;
    }

    for (int i = 11; x < i; i = i - 1) {
        print(x);
    }

    return 0;
}

bool isLarger(int x, int y) {
    return x > y;
}