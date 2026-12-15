
define Animal {

     private bool isCow = false;
     public vec2 position

     public void move() {
        position.x += 5;
        position.y++;
     }

     public void noise() {

     }

}

define Cow is Animal {

    private int speed = 10;
    public float position = 5.3;

    public void noise() {
        print(position);
    }
}
