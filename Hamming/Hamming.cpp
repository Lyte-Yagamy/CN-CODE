#include <iostream>
#include <iomanip>
#include <bitset>
using namespace std;

const int N = 11;  // 7 data bits + 4 parity bits (positions 1,2,4,8)

bool isParity(int pos) { return (pos & (pos - 1)) == 0; }  // 1, 2, 4, 8

// XOR of the positions of all 1-bits.
// 0 = no error, otherwise it is the position of the wrong bit.
int syndrome(int code[])
{
    int s = 0;
    for (int pos = 1; pos <= N; pos++)
        if (code[pos])
            s ^= pos;
    return s;
}

// Position 1 is the RIGHTMOST bit, so we print from N down to 1
void show(const string &title, int code[])
{
    cout << "\n" << title << "\n";
    cout << "Position : ";
    for (int pos = N; pos >= 1; pos--) cout << setw(3) << pos;
    cout << "\nType     : ";
    for (int pos = N; pos >= 1; pos--) cout << setw(3) << (isParity(pos) ? 'P' : 'D');
    cout << "\nBits     : ";
    for (int pos = N; pos >= 1; pos--) cout << setw(3) << code[pos];
    cout << "\n";
}

int main()
{
    int code[N + 1] = {0};
    char c;

    cout << "Enter one ASCII character: ";
    cin >> c;
    if (c < 0 || c > 127)
    {
        cout << "Only 7-bit ASCII (0-127) is allowed.\n";
        return 0;
    }
    cout << "7-bit data: " << bitset<7>(c) << "\n";

    // 1. SENDER: put data bits in the non-parity positions (LSB at the right)
    int bit = 0;
    for (int pos = 1; pos <= N; pos++)
        if (!isParity(pos))
            code[pos] = (c >> bit++) & 1;

    // 2. Parity bits (even parity): the syndrome's bits are exactly the parity bits
    int s = syndrome(code);
    for (int p = 1; p <= N; p *= 2)
        code[p] = (s & p) ? 1 : 0;

    show("Hamming code sent:", code);

    // 3. CHANNEL: flip one bit to create an error (optional)
    int err;
    cout << "\nFlip which position? (1-" << N << ", 0 = no error): ";
    cin >> err;
    if (err >= 1 && err <= N)
        code[err] ^= 1;

    show("Hamming code received:", code);

    // 4. RECEIVER: find and fix the error
    s = syndrome(code);
    if (s == 0)
        cout << "\nNo error found.\n";
    else
    {
        cout << "\nError found at position " << s << ", corrected.\n";
        code[s] ^= 1;
    }

    // 5. Read the data bits back out
    int out = 0;
    bit = 0;
    for (int pos = 1; pos <= N; pos++)
        if (!isParity(pos))
            out |= code[pos] << bit++;

    cout << "Decoded data: " << bitset<7>(out) << " = '" << (char)out << "'\n";
    return 0;
}
