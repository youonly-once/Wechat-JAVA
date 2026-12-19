package cn.shu.wechat.api;


import java.util.ArrayList;
import java.util.Scanner;

// 注意类名必须为 Main, 不要有任何 package xxx 信息
public class Test {
    public static void main(String[] args) {
        Scanner in1 = new Scanner(System.in);
        // 注意 hasNext 和 hasNextLine 的区别
        int n = in1.nextInt();
        ArrayList<Integer> arrayList = new ArrayList();
        int error = 0;
        int sum = 0;
        int suc = 0;
        for (int i = 0; i < n; i++) {
            Scanner in = new Scanner(System.in);
            String typeS = in.nextLine();
            String[] s = typeS.split(" ");
            String type = s[0];
            Integer x = Integer.valueOf(s[1]);
            if (type.equals("IN") && !arrayList.contains(x)) {
                arrayList.add(x);
                suc += 1;
            } else if (type.equals("IN") && arrayList.contains(x)) {
                error += 1;
            } else if (type.equals("OUT")) {
                int i1 = arrayList.indexOf(x);
                sum = sum + (arrayList.size() - i1);
                arrayList.remove(i1);

            }
        }

        System.out.print(suc);
        System.out.print(" ");
        System.out.print(error);

        System.out.print(" ");
        System.out.print(sum);

        System.out.print(" ");
        System.out.print(arrayList.size());

    }
}

