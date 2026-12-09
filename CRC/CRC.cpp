#include <iostream>
#include <string>
#include <sstream>
#include <bitset>
using namespace std;

const string GEN = "10011";  // x^4 + x + 1

// Modulo-2 (XOR) division, returns the remainder (last 4 bits)
string divide(string d)
{
    int n = GEN.size();
    for (size_t i = 0; i + n <= d.size(); i++)
        if (d[i] == '1')
            for (int j = 0; j < n; j++)
                d[i + j] = (d[i + j] == GEN[j]) ? '0' : '1';
    return d.substr(d.size() - (n - 1));
}

// Receiver: a frame is good if the remainder is all zeros
bool receive(const string &frame)
{
    string rem = divide(frame);
    cout << "Received  : " << frame << "\n";

    if (rem.find('1') != string::npos)
    {
        cout << "Remainder " << rem << " -> error detected, frame discarded (NACK)\n";
        return false;
    }

    string data = frame.substr(0, frame.size() - (GEN.size() - 1));
    string text;
    for (size_t i = 0; i + 8 <= data.size(); i += 8)
        text += (char)bitset<8>(data.substr(i, 8)).to_ulong();

    cout << "Remainder " << rem << " -> no error, message '" << text << "' (ACK)\n";
    return true;
}

int main()
{
    // SENDER: message -> bits -> add CRC
    string msg, data;
    cout << "Message (ASCII): ";
    getline(cin, msg);

    for (unsigned char ch : msg)
        data += bitset<8>(ch).to_string();

    string crc = divide(data + string(GEN.size() - 1, '0'));
    string frame = data + crc;

    cout << "Data bits : " << data << "\n";
    cout << "CRC bits  : " << crc << "\n";
    cout << "Frame     : " << frame << "\n";

    // CHANNEL: flip chosen bits (positions counted from the left, starting at 1)
    string sent = frame;
    string line;
    int p;
    cout << "Positions to flip (space separated, 0 = none): ";
    getline(cin, line);
    istringstream in(line);
    while (in >> p)
        if (p >= 1 && p <= (int)sent.size())
            sent[p - 1] = (sent[p - 1] == '0') ? '1' : '0';

    cout << "Sent      : " << sent << "\n\n";

    // RECEIVER: check; if corrupted, the sender retransmits the original frame
    if (!receive(sent))
    {
        cout << "\nResending original frame...\n";
        receive(frame);
    }
    return 0;
}
