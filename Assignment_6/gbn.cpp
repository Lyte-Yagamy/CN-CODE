#include <iostream>
#include <cmath>
#include <algorithm>
using namespace std;


int main() {
    int n, m, lostFrame;


    cout << "Enter number of frames: ";
    cin >> n;


    cout << "Enter number of bits for sequence number: ";
    cin >> m;


    int windowSize = pow(2, m) - 1;


    cout << "Calculated Window Size: " << windowSize << endl;


    cout << "Enter frame number to simulate loss (0 for no loss): ";
    cin >> lostFrame;


    int base = 1;


    cout << "\nGo-Back-N Sliding Window Protocol\n";


    while (base <= n) {
        int end = min(base + windowSize - 1, n);
        bool lost = false;


        cout << "\nSending frames: ";
        for (int i = base; i <= end; i++)
            cout << i << " ";
        cout << endl;


        for (int i = base; i <= end; i++) {
            cout << "Receiver receives Frame " << i;


            if (i == lostFrame && lostFrame != 0) {
                cout << " [LOST]\n";
                lost = true;
                break;
            }


            cout << " -> ACK " << i << endl;
        }


        if (lost) {
            cout << "\nTimeout! Retransmitting from Frame "
                 << lostFrame << endl;


            for (int i = lostFrame; i <= end; i++)
                cout << "Retransmitting Frame " << i
                     << " -> ACK " << i << endl;


            base = end + 1;
            lostFrame = 0;
        } else {
            base = end + 1;
        }
    }


    cout << "\nAll frames transmitted successfully.\n";
    return 0;
}
