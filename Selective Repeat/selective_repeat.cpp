#include <iostream>
#include <algorithm>
using namespace std;

int main() {
    int n, m, lostFrame;

    cout << "Enter number of frames: ";
    cin >> n;

    cout << "Enter number of bits for sequence number: ";
    cin >> m;

    int windowSize = 1 << (m - 1);   // Selective Repeat: window = 2^(m-1)

    cout << "Calculated Window Size: " << windowSize << endl;

    cout << "Enter frame number to simulate loss (0 for no loss): ";
    cin >> lostFrame;

    int base = 1;

    cout << "\nSelective Repeat Sliding Window Protocol\n";

    while (base <= n) {
        int end = min(base + windowSize - 1, n);
        bool lost = false;

        cout << "\nSending frames: ";
        for (int i = base; i <= end; i++)
            cout << i << " ";
        cout << endl;

        // Every frame is checked on its own: a lost frame does NOT stop the others
        for (int i = base; i <= end; i++) {
            cout << "Receiver receives Frame " << i;

            if (i == lostFrame && lostFrame != 0) {
                cout << " [LOST]\n";
                lost = true;
            } else if (lost)
                cout << " -> ACK " << i << " (buffered, waiting for Frame " << lostFrame << ")\n";
            else
                cout << " -> ACK " << i << " (delivered)\n";
        }

        if (lost) {
            cout << "\nTimeout! Retransmitting ONLY Frame " << lostFrame << endl;
            cout << "Retransmitting Frame " << lostFrame << " -> ACK " << lostFrame << endl;
            cout << "Receiver delivers Frames " << lostFrame << " to " << end << " in order\n";
            lostFrame = 0;
        }

        base = end + 1;
    }

    cout << "\nAll frames transmitted successfully.\n";
    return 0;
}
