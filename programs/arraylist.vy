
define ArrayList {

    int size = 0;
    int arraySize = 8;
    int[] values = new int[8];

    void add(int x) {
        this.values[this.size] = x;
        this.size++;

        if (this.size == this.arraySize) {
            this.arraySize = this.arraySize * 2;
            int[] newValues = new int[this.arraySize];

            for (int i = 0; i < this.size; i = i + 1) {
                newValues[i] = this.values[i];
            }

            this.values = newValues;
        }

        return;
    }

    int get(int index) {
        return this.values[index];
    }
}

int main() {

    ArrayList list = new ArrayList();

    for (int i = 0; i < 32; i = i + 1) {
        list.add(i);
    }

    for (int j = 0; j < list.size; j = j + 1) {
        print(list.get(j));
    }

    return 0;
}