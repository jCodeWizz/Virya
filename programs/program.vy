
define Animal {

     private bool isCow = false;
     public vec2 position

     public void move() {
        this.position.x += 5;
        this.position.y++;
     }

     public void noise() {

     }

}

define Cow inherit Animal {

    private int speed = 10;
    public float position = 5.3;

    public void noise() {
        print(this.position);
    }
}
