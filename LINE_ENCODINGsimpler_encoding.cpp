#include <iostream>
#include <vector>
#include <string>
using namespace std;

string names[] = {"", "UNIPOLAR NRZ", "POLAR NRZ-L", "POLAR NRZ-I", "POLAR RZ",
                  "BIPOLAR AMI", "MANCHESTER", "DIFFERENTIAL MANCHESTER"};

// Turn the data bits into a list of signal levels (+1, 0, -1)
vector<int> encode(int type, const string &data)
{
    vector<int> s;
    int level = (type == 7) ? 1 : -1;

    for (char c : data)
    {
        bool one = (c == '1');
        switch (type)
        {
        case 1: s.push_back(one ? 1 : 0); break;               // Unipolar NRZ
        case 2: s.push_back(one ? 1 : -1); break;              // Polar NRZ-L
        case 3: if (one) level = -level;                       // Polar NRZ-I
                s.push_back(level); break;
        case 4: s.push_back(one ? 1 : -1); s.push_back(0); break;  // Polar RZ
        case 5: if (one) level = -level;                       // Bipolar AMI
                s.push_back(one ? level : 0); break;
        case 6: s.push_back(one ? -1 : 1);                     // Manchester
                s.push_back(one ? 1 : -1); break;
        case 7: if (!one) level = -level;                      // Differential Manchester
                s.push_back(level);
                level = -level;
                s.push_back(level); break;
        }
    }
    return s;
}

// Draw the signal using '-' for flat parts and '|' for jumps
void draw(int type, const string &data)
{
    vector<int> signal = encode(type, data);
    int perBit = (type == 4 || type >= 6) ? 2 : 1;  // samples per bit
    int cell = 4;                                    // characters per sample

    cout << "\n=== " << names[type] << " ===\n";
    cout << "Data  ";
    for (char b : data)
        cout << b << string(cell * perBit - 1, ' ');
    cout << "\n";

    string tags[] = {"+V    ", "0     ", "-V    "};
    int levels[] = {1, 0, -1};

    for (int r = 0; r < 3; r++)
    {
        cout << tags[r];
        for (size_t i = 0; i < signal.size(); i++)
        {
            int prev = (i == 0) ? signal[0] : signal[i - 1];
            int lo = min(prev, signal[i]), hi = max(prev, signal[i]);
            bool jump = (prev != signal[i]) && levels[r] >= lo && levels[r] <= hi;
            bool here = (signal[i] == levels[r]);

            cout << (jump ? '|' : here ? '-' : ' ');
            cout << (here ? "---" : "   ");
        }
        cout << "\n";
    }
}

int main()
{
    string data;
    cout << "Enter data bits: ";
    cin >> data;

    if (data.find_first_not_of("01") != string::npos)
    {
        cout << "Enter only 0 and 1.\n";
        return 0;
    }

    int choice;
    do
    {
        cout << "\n--- MENU (" << data << ") ---\n";
        for (int i = 1; i <= 7; i++)
            cout << i << ". " << names[i] << "\n";
        cout << "8. Display All\n0. Exit\nChoice: ";
        cin >> choice;

        if (choice >= 1 && choice <= 7)
            draw(choice, data);
        else if (choice == 8)
            for (int i = 1; i <= 7; i++)
                draw(i, data);
        else if (choice != 0)
            cout << "Invalid choice! Enter 0-8.\n";

    } while (choice != 0);

    return 0;
}
