
int main() {
    int x = fib(5);
    int y = fib(10);
    print(x);
    print(y);

    print(x * y);

    return 0;
}

int fib(int n) {
    if (n == 0) {
        return 0;
    }

    if (n == 1) {
        return 1;
    }

    return fib(n - 1) + fib(n - 2);
}