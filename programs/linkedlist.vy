
define Value {

    int value = 0;
    Value next = null;

    void addValue(int val) {

        if (this.next == null) {
            Value v = new Value();
            v.value = val;
            this.next = v;

            return;
        }

        Value n = this.next;
        n.addValue(val);

        return;
    }

    int get(int index) {
        if (index == 0) {
            return this.value;
        }

        if (this.next == null) {
            return null;
        }

        Value v = this.next;

        return v.get(index - 1);
    }
}

define List {

    int size = 0;
    Value start = null;

    void addValue(int val) {
        this.size++;

        if (this.start == null) {
            Value v = new Value();
            v.value = val;
            this.start = v;
            return;
        }

        Value v = this.start;
        v.addValue(val);

        return;
    }

    int get(int index) {

        Value v = this.start;

        if (v == null) {
            return null;
        }

        return v.get(index);
    }

    int findValue(int val) {
        return 0;
    }
}

int main() {

    List list = new List();
    list.addValue(5);
    list.addValue(3);

    for (int i = 0; i < list.size; i = i + 1) {
        print(list.get(i));
    }

    return 0;
}
