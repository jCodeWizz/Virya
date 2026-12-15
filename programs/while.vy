

global int xhggh = 10;

int main() {

    int x = -10;
    bool y = FALSE;

    x += isLarger(x, y);

    for (int i = 11; x < i; i = i - 1) {
        print(x);
    }

    return 0;
}

int isLarger(int x, bool y) {

    if (y) {
        return x;
    }

    return 0;
}